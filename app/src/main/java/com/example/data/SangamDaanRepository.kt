package com.example.data

import android.content.Context
import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale

object SangamDaanRepository {

    private val SLUG_SANITIZE_REGEX = Regex("[^a-zA-Z0-9_\\-]")
    private val ORG_BANNER_REGEX = Regex(
        """<div[^>]*class=["'][^"']*\borg-banner\b[^"']*["'][^>]*>(.*?)</div>\s*</div>|<div[^>]*class=["'][^"']*\borg-banner\b[^"']*["'][^>]*>(.*?)(?=<div[^>]*class=["'][^"']*\b(?:daan-tabs|daan-body|daan-card|info-block|login-prompt)\b|</header>|<section)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val IMG_SRC_REGEX = Regex("""<img[^>]+(?:data-src|src)=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val ORG_NAME_REGEX = Regex("""<div[^>]*class=["'][^"']*\borg-name\b[^"']*["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val EVENT_TAG_REGEX = Regex("""<div[^>]*class=["'][^"']*\bevent-tag\b[^"']*["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val INFO_BLOCK_REGEX = Regex("""<div[^>]*class=["'][^"']*\binfo-block\b[^"']*["'][^>]*>(.*?)(?=</div>\s*(?:<footer|<div[^>]*class=["'][^"']*\bfooter\b|</main>|</body>|$))""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val INFO_EMPTY_REGEX = Regex("""<div[^>]*class=["'][^"']*\binfo-empty\b[^"']*["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val H3_REGEX = Regex("""<h3[^>]*>(.*?)</h3>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val FOOTER_ORG_EN_REGEX = Regex("""SHRI\s+SANATANAM\s*[·•|]\s*([^<\n\r]+)""", RegexOption.IGNORE_CASE)
    private val HR_SPLIT_REGEX = Regex("""<hr[^>]*>""", RegexOption.IGNORE_CASE)
    private val LOGIN_PROMPT_CLASS_REGEX = Regex("""class=["'][^"']*\blogin-prompt\b[^"']*["']""", RegexOption.IGNORE_CASE)
    private val DAAN_FORM_PRESENT_REGEX = Regex("""(?:class=["'][^"']*\bdaan-form\b|id=["']form-dhan["'])""", RegexOption.IGNORE_CASE)
    private val SCRIPT_STYLE_REGEX = Regex("""<(script|style)[^>]*>.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val BR_TAG_REGEX = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
    private val BLOCK_CLOSE_REGEX = Regex("""</(p|div|li|h[1-6]|tr)>""", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val MULTI_NEWLINE_REGEX = Regex("""\n{3,}""")

    fun sanitizeOrgSlug(raw: String): String {
        return raw.trim().trimStart('@').replace(SLUG_SANITIZE_REGEX, "")
    }

    fun buildDaanUrl(orgUsername: String, eventId: Long = 0L): String {
        val slug = sanitizeOrgSlug(orgUsername)
        return if (eventId > 0L) {
            "https://shrisanatanam.com/sangam/profile/daan/$slug/$eventId"
        } else {
            "https://shrisanatanam.com/sangam/profile/daan/$slug"
        }
    }

    suspend fun fetchDaanPage(
        context: Context,
        orgUsername: String,
        eventId: Long = 0L,
        fallbackOrgNameHi: String = "",
        fallbackOrgNameEn: String = "",
        fallbackOrgPhotoUrl: String = ""
    ): Result<SangamDaanPageData> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = sanitizeOrgSlug(orgUsername)
            if (slug.isBlank()) {
                throw IllegalArgumentException("अमान्य संगठन यूज़रनेम")
            }
            val url = buildDaanUrl(slug, eventId)
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "https://shrisanatanam.com/sangam/$slug")
                .get()
                .build()

            val cachedBalance = SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount
            val localLoggedIn = SanatanamNetworkClient.isLoggedIn(context)

            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || html.isBlank()) {
                    throw IllegalStateException("दान पेज लोड नहीं हो सका (HTTP ${resp.code})")
                }
                val parsed = parseDaanPageHtml(
                    html = html,
                    orgUsername = slug,
                    eventId = eventId
                )
                parsed.copy(
                    orgNameHi = parsed.orgNameHi.ifBlank { fallbackOrgNameHi.ifBlank { slug } },
                    orgNameEn = parsed.orgNameEn.ifBlank { fallbackOrgNameEn },
                    orgPhotoUrl = parsed.orgPhotoUrl.takeIf { isRealProfilePhotoUrl(it) }
                        ?: fallbackOrgPhotoUrl.takeIf { isRealProfilePhotoUrl(it) }.orEmpty(),
                    isLoggedIn = parsed.isLoggedIn && localLoggedIn,
                    walletBalanceInr = cachedBalance
                )
            }
        }
    }

    suspend fun submitDaan(
        context: Context,
        orgUsername: String,
        eventId: Long = 0L,
        type: SangamDaanType,
        amount: String = "",
        itemName: String = "",
        quantity: String = "",
        unit: String = "kg",
        sevaName: String = "",
        note: String = ""
    ): Result<SangamDaanSubmitResult> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = sanitizeOrgSlug(orgUsername)
            if (slug.isBlank()) {
                return@runCatching SangamDaanSubmitResult(
                    ok = false,
                    msg = "अमान्य संगठन यूज़रनेम"
                )
            }
            val url = buildDaanUrl(slug, eventId)
            val bodyBuilder = FormBody.Builder()
                .add("daan_action", "1")
                .add("daan_type", type.key)

            when (type) {
                SangamDaanType.DHAN -> {
                    val parsedAmt = amount.trim().toDoubleOrNull()
                    if (parsedAmt == null || parsedAmt < 1.0) {
                        return@runCatching SangamDaanSubmitResult(
                            ok = false,
                            msg = "कृपया कम से कम ₹1 की सही धनराशि दर्ज करें।"
                        )
                    }
                    bodyBuilder
                        .add("amount", String.format(Locale.US, "%.2f", parsedAmt))
                        .add("note", note.trim())
                }

                SangamDaanType.ANN -> {
                    val cleanItem = itemName.trim()
                    val parsedQty = quantity.trim().toDoubleOrNull()
                    if (cleanItem.isBlank()) {
                        return@runCatching SangamDaanSubmitResult(
                            ok = false,
                            msg = "कृपया अन्न / सामग्री का नाम लिखें।"
                        )
                    }
                    if (parsedQty == null || parsedQty <= 0.0) {
                        return@runCatching SangamDaanSubmitResult(
                            ok = false,
                            msg = "कृपया सही मात्रा दर्ज करें।"
                        )
                    }
                    val cleanUnit = if (unit.equals("g", ignoreCase = true)) "g" else "kg"
                    bodyBuilder
                        .add("item_name", cleanItem)
                        .add("quantity", quantity.trim())
                        .add("unit", cleanUnit)
                        .add("note", note.trim())
                }

                SangamDaanType.SEVA -> {
                    val cleanSeva = sevaName.trim()
                    val parsedQty = (quantity.trim().toIntOrNull() ?: 1).coerceAtLeast(1)
                    if (cleanSeva.isBlank()) {
                        return@runCatching SangamDaanSubmitResult(
                            ok = false,
                            msg = "कृपया सेवा का नाम लिखें।"
                        )
                    }
                    bodyBuilder
                        .add("seva_name", cleanSeva)
                        .add("quantity", parsedQty.toString())
                        .add("note", note.trim())
                }
            }

            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json, text/plain, */*")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Referer", url)
                .post(bodyBuilder.build())
                .build()

            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val result = parseDaanSubmitResponse(raw)
                // Immediately sync local cached INR wallet balance after instant Dhan donation
                if (result.ok && type == SangamDaanType.DHAN && result.newBalance != null && result.newBalance >= 0.0) {
                    val existing = SanatanamNetworkClient.loadCachedWallet(context) ?: InrWalletData()
                    val formatted = String.format(Locale.US, "%.2f", result.newBalance)
                    SanatanamNetworkClient.saveCachedWallet(
                        context = context,
                        wallet = existing.copy(
                            balanceAmount = result.newBalance,
                            balanceFormatted = formatted,
                            isLive = true
                        )
                    )
                }
                if (result.ok || result.msg.isNotBlank()) {
                    result
                } else {
                    SangamDaanSubmitResult(
                        ok = false,
                        msg = "दान अनुरोध पूरा नहीं हो सका (HTTP ${resp.code})"
                    )
                }
            }
        }
    }

    /**
     * Pure testable parser for exact `/sangam/profile/daan/{org}[/{event}]` GET HTML.
     */
    fun parseDaanPageHtml(
        html: String,
        orgUsername: String,
        eventId: Long = 0L
    ): SangamDaanPageData {
        val cleanSlug = sanitizeOrgSlug(orgUsername)
        val bannerHtml = ORG_BANNER_REGEX.find(html)?.let { match ->
            match.groupValues[1].ifBlank { match.groupValues[2] }
        }.orEmpty()

        val rawPhoto = IMG_SRC_REGEX.find(bannerHtml)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.let { PortalUrls.resolveAssetUrl(it, "") }
            .orEmpty()
        val orgPhotoUrl = if (isRealProfilePhotoUrl(rawPhoto)) rawPhoto else ""

        val orgNameHi = ORG_NAME_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.let { cleanHtmlToPlainText(it) }
            .orEmpty()

        val eventTitleFromTag = EVENT_TAG_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.let { cleanHtmlToPlainText(it) }
            ?.replace(Regex("""^कार्यक्रम\s*[:：]\s*"""), "")
            ?.trim()
            .orEmpty()

        val hasLoginPrompt = LOGIN_PROMPT_CLASS_REGEX.containsMatchIn(html)
        val hasDaanForm = DAAN_FORM_PRESENT_REGEX.containsMatchIn(html)
        val isLoggedIn = hasDaanForm && !hasLoginPrompt

        val infoBlockHtml = INFO_BLOCK_REGEX.find(html)?.groupValues?.getOrNull(1).orEmpty()
        var eventTitle = eventTitleFromTag
        var eventInfoText = ""
        var donationInfoText = ""

        if (infoBlockHtml.isNotBlank()) {
            val emptyMatch = INFO_EMPTY_REGEX.find(infoBlockHtml)?.groupValues?.getOrNull(1)
            val withoutHrSplit = HR_SPLIT_REGEX.split(infoBlockHtml, limit = 2)
            if (withoutHrSplit.size == 2) {
                val topPart = withoutHrSplit[0]
                if (eventTitle.isBlank()) {
                    eventTitle = H3_REGEX.find(topPart)?.groupValues?.getOrNull(1)
                        ?.let { cleanHtmlToPlainText(it) }
                        .orEmpty()
                }
                val topWithoutH3 = H3_REGEX.replace(topPart, "")
                eventInfoText = cleanHtmlToPlainText(topWithoutH3)
                donationInfoText = cleanHtmlToPlainText(
                    INFO_EMPTY_REGEX.replace(withoutHrSplit[1], "")
                ).ifBlank {
                    emptyMatch?.let { cleanHtmlToPlainText(it) }.orEmpty()
                }
            } else {
                val h3Text = H3_REGEX.find(infoBlockHtml)?.groupValues?.getOrNull(1)
                    ?.let { cleanHtmlToPlainText(it) }
                    .orEmpty()
                if (eventId > 0L && h3Text.isNotBlank() && eventTitle.isBlank()) {
                    eventTitle = h3Text
                }
                val stripped = INFO_EMPTY_REGEX.replace(infoBlockHtml, "")
                donationInfoText = cleanHtmlToPlainText(
                    if (eventId > 0L) H3_REGEX.replace(stripped, "") else stripped
                ).ifBlank {
                    emptyMatch?.let { cleanHtmlToPlainText(it) }.orEmpty()
                }
            }
        }

        val orgNameEn = FOOTER_ORG_EN_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            .orEmpty()

        return SangamDaanPageData(
            orgUsername = cleanSlug,
            eventId = eventId,
            orgNameHi = orgNameHi,
            orgNameEn = orgNameEn,
            orgPhotoUrl = orgPhotoUrl,
            eventTitle = eventTitle,
            eventInfoText = eventInfoText,
            donationInfoText = donationInfoText,
            isLoggedIn = isLoggedIn,
            isFromServer = true
        )
    }

    /**
     * Pure testable parser for exact `daan.php` POST JSON response.
     */
    fun parseDaanSubmitResponse(rawJson: String): SangamDaanSubmitResult {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) {
            return SangamDaanSubmitResult(
                ok = false,
                msg = "सर्वर से खाली उत्तर मिला।"
            )
        }
        return runCatching {
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            val jsonStr = if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
            val obj = JSONObject(jsonStr)
            val ok = obj.optBoolean("ok", false)
            val msg = obj.optString("msg", "").trim()
            val code = obj.optString("code", "").trim()
            val newBalance = if (obj.has("new_balance") && !obj.isNull("new_balance")) {
                obj.optDouble("new_balance", Double.NaN).takeIf { !it.isNaN() && it >= 0.0 }
            } else {
                null
            }
            val requiresLogin = !ok && (
                msg.contains("लॉगिन", ignoreCase = true) ||
                    msg.contains("login", ignoreCase = true)
                )
            SangamDaanSubmitResult(
                ok = ok,
                msg = msg.ifBlank { if (ok) "दान सफल!" else "दान अनुरोध असफल रहा।" },
                requestCode = code,
                newBalance = newBalance,
                requiresLogin = requiresLogin
            )
        }.getOrElse {
            SangamDaanSubmitResult(
                ok = false,
                msg = "अमान्य सर्वर उत्तर प्राप्त हुआ। कृपया पुनः प्रयास करें।",
                requiresLogin = trimmed.contains("लॉगिन", ignoreCase = true)
            )
        }
    }

    internal fun cleanHtmlToPlainText(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        val prepped = rawHtml
            .replace(SCRIPT_STYLE_REGEX, "")
            .replace(BR_TAG_REGEX, "\n")
            .replace(BLOCK_CLOSE_REGEX, "\n")
        val decoded = runCatching {
            Html.fromHtml(prepped, Html.FROM_HTML_MODE_COMPACT).toString()
        }.getOrElse {
            prepped.replace(HTML_TAG_REGEX, " ")
        }
        return decoded
            .replace('\u00A0', ' ')
            .lines()
            .map { it.trim() }
            .joinToString("\n")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }
}
