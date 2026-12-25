package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.URLDecoder
import java.net.URLEncoder

object SangamDaanListRepository {

    private val SLUG_SANITIZE_REGEX = Regex("[^a-zA-Z0-9._\\-]")
    private val ORG_BANNER_REGEX = Regex(
        """<div[^>]*class=["'][^"']*\borg-banner\b[^"']*["'][^>]*>(.*?)(?=<section|<div[^>]*class=["'][^"']*\b(?:week|pager|empty)\b|</div>\s*(?:<section|<div[^>]*class=["'][^"']*\b(?:week|pager|empty)\b))""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val ORG_NAME_REGEX = Regex("""<div[^>]*class=["'][^"']*\borg-name\b[^"']*["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val ORG_SUB_REGEX = Regex("""<div[^>]*class=["'][^"']*\borg-sub\b[^"']*["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val IMG_SRC_REGEX = Regex("""<img[^>]+(?:data-src|src)=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val WEEK_SECTION_REGEX = Regex("""<section[^>]*class=["'][^"']*\bweek\b[^"']*["'][^>]*>(.*?)</section>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val WEEK_TITLE_REGEX = Regex("""<span[^>]*class=["'][^"']*\bweek-title\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val WEEK_RANGE_REGEX = Regex("""<span[^>]*class=["'][^"']*\bweek-range\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val WEEK_COUNT_REGEX = Regex("""<span[^>]*class=["'][^"']*\bweek-count\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val ROW_SPLIT_REGEX = Regex("""<div[^>]*class=["'][^"']*\brow\b[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val PROFILE_HREF_REGEX = Regex("""<a[^>]*class=["'][^"']*\b(?:photo-link|donor-name)\b[^"']*["'][^>]*href=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val DONOR_NAME_REGEX = Regex("""<(?:a|span)[^>]*class=["'][^"']*\bdonor-name\b[^"']*["'][^>]*>(.*?)</(?:a|span)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val DONOR_HANDLE_REGEX = Regex("""<span[^>]*class=["'][^"']*\bdonor-handle\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val WHEN_REGEX = Regex("""<span[^>]*class=["'][^"']*\bwhen\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val RECEIPT_LINK_REGEX = Regex("""<a[^>]*class=["'][^"']*\breceipt\b[^"']*["'][^>]*href=["']([^"']+)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val RECEIPT_STATIC_REGEX = Regex("""<div[^>]*class=["'][^"']*\breceipt\b[^"']*["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val TAG_REGEX = Regex("""<span[^>]*class=["'][^"']*\btag\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val VIVRAN_REGEX = Regex("""<span[^>]*class=["'][^"']*\bvivran\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val AMOUNT_REGEX = Regex("""<span[^>]*class=["'][^"']*\bamount\b[^"']*["'][^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val PAGER_CUR_REGEX = Regex("""<span[^>]*class=["'][^"']*\bcur\b[^"']*["'][^>]*>\s*(\d+)\s*/\s*(\d+)\s*</span>""", RegexOption.IGNORE_CASE)
    private val USERNAME_FROM_HREF_REGEX = Regex("""/sangam/(?:profile/)?([^/?#"']+)""", RegexOption.IGNORE_CASE)

    fun sanitizeOrgSlug(raw: String): String {
        return raw.trim().trimStart('@').replace(SLUG_SANITIZE_REGEX, "")
    }

    fun buildDaanListUrl(orgUsername: String, page: Int = 1): String {
        val slug = sanitizeOrgSlug(orgUsername)
        val enc = URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
        val base = "https://shrisanatanam.com/sangam/profile/daan-list/$enc"
        return if (page > 1) "$base?page=$page" else base
    }

    suspend fun fetchDaanList(
        context: Context,
        orgUsername: String,
        page: Int = 1,
        fallbackOrgNameHi: String = "",
        fallbackOrgPhotoUrl: String = ""
    ): Result<SangamDaanListPageData> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = sanitizeOrgSlug(orgUsername)
            if (slug.isBlank()) throw IllegalArgumentException("अमान्य संगठन यूज़रनेम")
            val safePage = page.coerceAtLeast(1)
            val url = buildDaanListUrl(slug, safePage)

            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "https://shrisanatanam.com/sangam/$slug")
                .get()
                .build()

            SanatanamNetworkClient.okHttpClient(context).newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || html.isBlank()) {
                    throw IllegalStateException("दान सूची लोड नहीं हो सकी (HTTP ${resp.code})")
                }
                val parsed = parseDaanListHtml(html = html, orgUsername = slug, requestedPage = safePage)
                parsed.copy(
                    orgNameHi = parsed.orgNameHi.ifBlank { fallbackOrgNameHi.ifBlank { slug } },
                    orgPhotoUrl = parsed.orgPhotoUrl.takeIf { isRealProfilePhotoUrl(it) }
                        ?: fallbackOrgPhotoUrl.takeIf { isRealProfilePhotoUrl(it) }.orEmpty()
                )
            }
        }
    }

    /**
     * Pure testable parser for exact `/sangam/profile/daan-list/{org_username}` HTML.
     */
    fun parseDaanListHtml(
        html: String,
        orgUsername: String,
        requestedPage: Int = 1
    ): SangamDaanListPageData {
        val cleanSlug = sanitizeOrgSlug(orgUsername)
        val bannerHtml = ORG_BANNER_REGEX.find(html)?.groupValues?.getOrNull(1).orEmpty()
        val rawOrgPhoto = IMG_SRC_REGEX.find(bannerHtml)?.groupValues?.getOrNull(1)
            ?.let { PortalUrls.resolveAssetUrl(it, "") }
            .orEmpty()
        val orgPhotoUrl = if (isRealProfilePhotoUrl(rawOrgPhoto)) rawOrgPhoto else ""
        val orgNameHi = ORG_NAME_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()
        val orgTagline = ORG_SUB_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()

        val weeks = buildList {
            WEEK_SECTION_REGEX.findAll(html).forEach { weekMatch ->
                val secHtml = weekMatch.groupValues[1]
                val wTitle = WEEK_TITLE_REGEX.find(secHtml)?.groupValues?.getOrNull(1)
                    ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
                    .orEmpty()
                    .ifBlank { "सप्ताह" }
                val wRange = WEEK_RANGE_REGEX.find(secHtml)?.groupValues?.getOrNull(1)
                    ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
                    .orEmpty()
                val wCount = WEEK_COUNT_REGEX.find(secHtml)?.groupValues?.getOrNull(1)
                    ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
                    .orEmpty()

                val chunks = ROW_SPLIT_REGEX.split(secHtml).drop(1)
                val items = chunks.mapNotNull { chunk ->
                    parseSingleDonationRow(chunk)
                }
                if (items.isNotEmpty()) {
                    add(
                        SangamDaanListWeekGroup(
                            weekTitle = wTitle,
                            weekRange = wRange,
                            countLabel = wCount.ifBlank { "${items.size} दान" },
                            items = items
                        )
                    )
                }
            }
        }

        val pagerMatch = PAGER_CUR_REGEX.find(html)
        val curPage = pagerMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(1) ?: requestedPage.coerceAtLeast(1)
        val totalPages = pagerMatch?.groupValues?.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(curPage) ?: 1

        return SangamDaanListPageData(
            orgUsername = cleanSlug,
            orgNameHi = orgNameHi,
            orgTagline = orgTagline,
            orgPhotoUrl = orgPhotoUrl,
            currentPage = curPage,
            totalPages = totalPages,
            weeks = weeks,
            isFromServer = true
        )
    }

    private fun parseSingleDonationRow(rowHtml: String): SangamDaanListItem? {
        val donorName = DONOR_NAME_REGEX.find(rowHtml)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()

        val handleRaw = DONOR_HANDLE_REGEX.find(rowHtml)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            ?.trim()
            ?.trimStart('@')
            .orEmpty()

        val rawProfileHref = PROFILE_HREF_REGEX.find(rowHtml)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.let { PortalUrls.resolveAssetUrl(it, "") }
            .orEmpty()

        val unameFromHref = USERNAME_FROM_HREF_REGEX.find(rawProfileHref)?.groupValues?.getOrNull(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            ?.trim()
            ?.trimStart('@')
            .orEmpty()

        val username = handleRaw.ifBlank { unameFromHref }

        val rawPhoto = IMG_SRC_REGEX.find(rowHtml)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.let { PortalUrls.resolveAssetUrl(it, "") }
            .orEmpty()
        val donorPhoto = if (isRealProfilePhotoUrl(rawPhoto)) rawPhoto else ""

        val timestampText = WHEN_REGEX.find(rowHtml)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()

        val receiptLinkMatch = RECEIPT_LINK_REGEX.find(rowHtml)
        val receiptUrl = receiptLinkMatch?.groupValues?.getOrNull(1)
            ?.trim()
            ?.let { PortalUrls.resolveAssetUrl(it, "") }
            .orEmpty()
        val receiptInner = receiptLinkMatch?.groupValues?.getOrNull(2)
            ?: RECEIPT_STATIC_REGEX.find(rowHtml)?.groupValues?.getOrNull(1).orEmpty()

        val emoji = TAG_REGEX.find(receiptInner)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()
        val desc = VIVRAN_REGEX.find(receiptInner)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()
        val amount = AMOUNT_REGEX.find(receiptInner)?.groupValues?.getOrNull(1)
            ?.let { SangamDaanRepository.cleanHtmlToPlainText(it) }
            .orEmpty()

        if (donorName.isBlank() && amount.isBlank() && desc.isBlank()) return null

        return SangamDaanListItem(
            donorName = donorName.ifBlank { username.ifBlank { "दानदाता" } },
            donorUsername = username,
            donorPhotoUrl = donorPhoto,
            donorProfileUrl = rawProfileHref.ifBlank {
                if (username.isNotBlank()) "https://shrisanatanam.com/sangam/$username" else ""
            },
            timestampText = timestampText,
            typeEmoji = emoji,
            description = desc,
            amountLabel = amount,
            receiptUrl = receiptUrl
        )
    }
}
