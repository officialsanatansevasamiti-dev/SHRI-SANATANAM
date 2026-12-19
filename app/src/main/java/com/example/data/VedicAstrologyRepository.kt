package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Request

data class AstroSlide(
    val imageUrl: String,
    val caption: String = "",
    val linkUrl: String = ""
)

data class AstroSlideshow(
    val slides: List<AstroSlide> = emptyList(),
    val aspectRatio: Float = 12f / 5f,
    val autoplayMs: Long = 4000L
)

object VedicAstrologyRepository {

    private val ASPECT_RATIO_REGEX = Regex("""aspect-ratio\s*:\s*(\d+(?:\.\d+)?)\s*/\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
    private val AUTOPLAY_SCRIPT_REGEX = Regex("""initSanatanamSlider\s*\([^,]+,\s*(\d+)\s*\)""", RegexOption.IGNORE_CASE)
    private val SLIDE_MARKER_REGEX = Regex("""(?is)<div\b[^>]*class=["'][^"']*\bss-slide\b[^"']*["'][^>]*>""")
    private val IMG_REGEX = Regex("""(?is)<img\b([^>]*)>""")
    private val ANCHOR_REGEX = Regex("""(?is)<a\b([^>]*)>""")
    private val ATTR_SRC_REGEX = Regex("""(?is)\bsrc\s*=\s*["']([^"']+)["']""")
    private val ATTR_ALT_REGEX = Regex("""(?is)\balt\s*=\s*["']([^"']*)["']""")
    private val ATTR_HREF_REGEX = Regex("""(?is)\bhref\s*=\s*["']([^"']+)["']""")

    private val SLIDESHOW_CANDIDATE_URLS = listOf(
        PortalUrls.ASTROLOGY_INDEX,
        "${PortalUrls.BASE_URL}/astrology/index.php",
        "${PortalUrls.BASE_URL}/vedic-astrology-%26-guidance/index.php"
    )

    suspend fun fetchTopSlideshow(context: Context): AstroSlideshow = withContext(Dispatchers.IO) {
        val client = SanatanamNetworkClient.okHttpClient(context)
        for (candidateUrl in SLIDESHOW_CANDIDATE_URLS) {
            val parsed = runCatching {
                val req = Request.Builder()
                    .url(candidateUrl)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use AstroSlideshow()
                    val html = resp.body?.string().orEmpty()
                    parseSlideshowHtml(html)
                }
            }.getOrDefault(AstroSlideshow())
            if (parsed.slides.isNotEmpty()) return@withContext parsed
        }
        AstroSlideshow()
    }

    /**
     * Parses server-rendered [slideshow id="2"] HTML produced by /granthalay/render_slideshow.php
     * (or /portal/render_slideshow.php) strictly inside the #ssSlot / .ss-wrap block.
     */
    fun parseSlideshowHtml(html: String): AstroSlideshow {
        if (html.isBlank()) return AstroSlideshow()
        val slotStart = html.indexOf("id=\"ssSlot\"").takeIf { it >= 0 }
            ?: html.indexOf("id='ssSlot'").takeIf { it >= 0 }
            ?: 0
        val wrapIdx = html.indexOf("ss-wrap", startIndex = slotStart).takeIf { it >= 0 }
            ?: html.indexOf("ss-wrap")
        if (wrapIdx < 0) return AstroSlideshow()

        val sliceStart = (wrapIdx - 60).coerceAtLeast(0)
        val sliceEndCandidates = listOf(
            html.indexOf("<section", wrapIdx),
            html.indexOf("</section>", wrapIdx),
            html.indexOf("class=\"hero\"", wrapIdx),
            (wrapIdx + 25000).coerceAtMost(html.length)
        ).filter { it > wrapIdx }
        val sliceEnd = sliceEndCandidates.minOrNull() ?: html.length
        val chunk = html.substring(sliceStart, sliceEnd)

        val aspectMatch = ASPECT_RATIO_REGEX.find(chunk)
        val aspectRatio = if (aspectMatch != null) {
            val w = aspectMatch.groupValues[1].toFloatOrNull() ?: 12f
            val h = aspectMatch.groupValues[2].toFloatOrNull() ?: 5f
            if (w > 0f && h > 0f) (w / h).coerceIn(1.2f, 3.2f) else 12f / 5f
        } else {
            12f / 5f
        }

        val autoMs = AUTOPLAY_SCRIPT_REGEX.find(html)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?.coerceIn(1800L, 15000L) ?: 4000L

        val markers = SLIDE_MARKER_REGEX.findAll(chunk).toList()
        val slides = buildList {
            for (i in markers.indices) {
                val start = markers[i].range.first
                val end = if (i + 1 < markers.size) markers[i + 1].range.first else chunk.length
                val block = chunk.substring(start, end)
                val imgAttrs = IMG_REGEX.find(block)?.groupValues?.getOrNull(1) ?: continue
                val rawSrc = ATTR_SRC_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty()
                val imageUrl = PortalUrls.resolveAssetUrl(rawSrc, "")
                if (imageUrl.isBlank()) continue

                val alt = decodeEntities(ATTR_ALT_REGEX.find(imgAttrs)?.groupValues?.getOrNull(1).orEmpty()).trim()
                val hrefRaw = ANCHOR_REGEX.find(block)?.groupValues?.getOrNull(1)
                    ?.let { ATTR_HREF_REGEX.find(it)?.groupValues?.getOrNull(1) }
                    .orEmpty()
                val linkUrl = if (hrefRaw.isBlank() || hrefRaw == "#") {
                    ""
                } else {
                    PortalUrls.resolveAssetUrl(decodeEntities(hrefRaw), "")
                }
                add(AstroSlide(imageUrl = imageUrl, caption = alt, linkUrl = linkUrl))
            }
        }

        return AstroSlideshow(slides = slides, aspectRatio = aspectRatio, autoplayMs = autoMs)
    }

    private fun decodeEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#039;", "'")
    }
}
