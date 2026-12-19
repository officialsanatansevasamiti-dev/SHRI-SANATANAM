package com.example

import com.example.data.PortalUrls
import com.example.data.SangamCollectionKind
import com.example.data.SangamParsers
import com.example.ui.sangam.StorySlideTimingMode
import com.example.ui.sangam.computeStoryVideoProgressFraction
import com.example.ui.sangam.resolveStorySlideTimingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SangamParsersAndLogicTest {

    @Test
    fun parseInitialFeedHtmlExtractsStoriesPostsSuggestionsAndPagination() {
        val sampleHtml = """
            <html>
            <body>
            <section class="royal-card rounded-3xl p-3.5">
              <div class="flex items-stretch gap-3.5">
                <div class="shrink-0 w-36">
                  <span class="text-[10px]">सुझाव</span>
                  <img src="https://shrisanatanam.com/media/dp/samiti.webp" alt=""/>
                  <div>
                    <p class="text-xs font-bold">सनातन सेवा समिति</p>
                    <p class="text-[11px]">@sanatan_seva_samiti</p>
                  </div>
                  <a href="/sangam/sanatan_seva_samiti">फॉलो करें</a>
                </div>
              </div>
            </section>
            <div id="feedLoadMore" data-offset="2" data-has-more="1" data-user=""></div>
            <script>
            const FEED_STORIES = [
              {
                "account_id": 1,
                "username": "sanatan_seva_samiti",
                "name": "सनातन सेवा समिति",
                "photo": "/media/dp/samiti.webp",
                "type": "organisation",
                "slides": [
                  {
                    "id": 11,
                    "type": "video",
                    "src": "https://shrisanatanam.com/media/stories/2026/12/story.mp4",
                    "caption": "दिव्य दर्शन [प्रातः आरती]",
                    "link": "",
                    "time": "2 घंटे पहले"
                  }
                ]
              }
            ];
            const FEED_POSTS = [
              {
                "id": 5,
                "code": "SP005",
                "type": "post",
                "aspect": "4:5",
                "orientation": "portrait",
                "title": "दिव्य संदेश",
                "caption": "सनातन धर्म की जय",
                "cover": "/media/post5.jpg",
                "media": [
                  {"type": "image", "src": "/media/post5.jpg", "url": "/media/post5.jpg", "thumb": ""}
                ],
                "link_url": "",
                "og_image": "",
                "og_title": "",
                "og_desc": "",
                "place": "काशी",
                "likes": 10,
                "comments": 2,
                "shares": 3,
                "views": 40,
                "namaskars": 7,
                "viewer_liked": true,
                "viewer_namaskar": false,
                "viewer_saved": true,
                "hide_like": false,
                "hide_namaskar": false,
                "allow_comments": 1,
                "time_ago": "1 दिन पहले",
                "is_followed": false,
                "owner": {
                  "id": 2,
                  "username": "sachchidanand_ji",
                  "name": "Swami Sachchidanand Ji",
                  "photo": "/media/dp/swami.webp",
                  "badge_label": "👑 VIP",
                  "frame": "/admin/assets/sanatanam-frame.png"
                },
                "permalink": "https://shrisanatanam.com/sangam/sachchidanand_ji/feed/post=5",
                "share_samvad": "https://shrisanatanam.com/samvad/share/SP005"
              }
            ];
            </script>
            </body>
            </html>
        """.trimIndent()

        val result = SangamParsers.parseInitialFeedHtml(sampleHtml)

        assertEquals(1, result.stories.size)
        assertEquals("सनातन सेवा समिति", result.stories[0].name)
        assertTrue(result.stories[0].slides[0].isVideo)
        assertEquals("दिव्य दर्शन [प्रातः आरती]", result.stories[0].slides[0].caption)

        assertEquals(1, result.suggestions.size)
        assertEquals("sanatan_seva_samiti", result.suggestions[0].username)
        assertEquals(1L, result.suggestions[0].accountId)

        assertEquals(1, result.posts.size)
        val post = result.posts[0]
        assertEquals(5L, post.id)
        assertEquals("Swami Sachchidanand Ji", post.owner.name)
        assertEquals("👑 VIP", post.owner.badgeLabel)
        assertEquals(PortalUrls.resolveAssetUrl("/admin/assets/sanatanam-frame.png"), post.owner.frame)
        assertTrue(post.viewerLiked)
        assertFalse(post.viewerNamaskar)
        assertTrue(post.viewerSaved)
        assertEquals(10, post.likes)
        assertEquals(7, post.namaskars)
        assertEquals(2, result.nextOffset)
        assertTrue(result.hasMore)
    }

    @Test
    fun parseCollectionHtmlParsesLikedNamaskarSavedAndBadgeCounts() {
        val html = """
            <span id="savedCountBadge">3</span>
            <div id="savedLoadMore" data-offset="1" data-has-more="0"></div>
            <script>
            const SAVED_POSTS = [
              {
                "id": 9,
                "title": "सेव्ड ग्रंथ पोस्ट",
                "viewer_saved": true,
                "owner": {"id": 4, "username": "Sanatan_dharma_aashram", "name": "सनातन धर्म आश्रम"}
              }
            ];
            </script>
        """.trimIndent()

        val col = SangamParsers.parseInitialCollectionHtml(html, SangamCollectionKind.SAVED)
        assertEquals(3, col.totalCount)
        assertEquals(1, col.posts.size)
        assertTrue(col.posts[0].viewerSaved)
        assertEquals(1, col.nextOffset)
        assertFalse(col.hasMore)
    }

    @Test
    fun parseLoadMorePostsResponseHandlesAjaxPayload() {
        val ajaxJson = """
            {
              "ok": true,
              "offset": 16,
              "has_more": false,
              "posts": [
                {"id": 99, "title": "नई पोस्ट", "likes": 4, "namaskars": 2, "owner": {"id": 8, "username": "test", "name": "भक्त"}}
              ]
            }
        """.trimIndent()

        val res = SangamParsers.parseLoadMorePostsResponse(ajaxJson)
        assertTrue(res.ok)
        assertEquals(16, res.nextOffset)
        assertFalse(res.hasMore)
        assertEquals(1, res.posts.size)
        assertEquals(99L, res.posts[0].id)
    }

    @Test
    fun storyVideoSlidesPlayFullNaturalDurationWithoutFixedTimerTrimming() {
        assertEquals(
            StorySlideTimingMode.FULL_NATURAL_VIDEO_DURATION,
            resolveStorySlideTimingMode(isVideo = true)
        )
        assertEquals(
            StorySlideTimingMode.FIXED_IMAGE_TIMER,
            resolveStorySlideTimingMode(isVideo = false)
        )

        // Verify a 60-second video reports fractional progress directly from full duration (no 4.5s trim!)
        assertEquals(0.25f, computeStoryVideoProgressFraction(positionMs = 15_000L, durationMs = 60_000L), 0.001f)
        assertEquals(0.75f, computeStoryVideoProgressFraction(positionMs = 45_000L, durationMs = 60_000L), 0.001f)
        assertEquals(1.0f, computeStoryVideoProgressFraction(positionMs = 60_000L, durationMs = 60_000L), 0.001f)
        assertEquals(0f, computeStoryVideoProgressFraction(positionMs = 5_000L, durationMs = -1L), 0.001f)
    }

    @Test
    fun parseLoadMorePostsResponseHandlesDatabasePlainTextWithoutLeakingJsonException() {
        val dbError = "Database connection failed: SQLSTATE[HY000]"
        val res = SangamParsers.parseLoadMorePostsResponse(dbError)
        assertFalse(res.ok)
        assertFalse(res.message.contains("JSONObject"))
        assertFalse(res.message.contains("java.lang.String"))
        assertTrue(res.message.contains("डेटाबेस"))
    }

    @Test
    fun parseLoadMorePostsResponseFlagsUnknownActionAndMapsFriendlyMessage() {
        val unknownJson = """{"ok":false,"msg":"Unknown action"}"""
        val res = SangamParsers.parseLoadMorePostsResponse(unknownJson)
        assertFalse(res.ok)
        assertTrue(res.isUnknownAction)
        assertTrue(res.message.contains("feed.php"))
    }

    @Test
    fun parseLoadMorePostsResponseExtractsJsonAfterLeadingPhpNotice() {
        val noisy = """Notice: Undefined index in feed.php on line 12
            {"ok":true,"offset":10,"has_more":false,"posts":[{"id":77,"title":"सत्संग","owner":{"id":1,"username":"u","name":"भक्त"}}]}"""
        val res = SangamParsers.parseLoadMorePostsResponse(noisy)
        assertTrue(res.ok)
        assertEquals(10, res.nextOffset)
        assertEquals(1, res.posts.size)
        assertEquals(77L, res.posts[0].id)
    }

    @Test
    fun parseLoadMorePostsResponseHandlesHtmlErrorPageGracefully() {
        val html = "<!DOCTYPE html><html><body>500 Server Error</body></html>"
        val res = SangamParsers.parseLoadMorePostsResponse(html)
        assertFalse(res.ok)
        assertFalse(res.message.contains("JSONObject"))
        assertTrue(res.message.isNotBlank())
    }
}
