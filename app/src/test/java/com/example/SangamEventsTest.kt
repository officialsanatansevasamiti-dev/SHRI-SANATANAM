package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.SangamEventDetail
import com.example.data.SangamEventDonor
import com.example.data.SangamEventHighlight
import com.example.data.SangamEventListPageData
import com.example.data.SangamEventLiveLink
import com.example.data.SangamEventPerson
import com.example.data.SangamEventPost
import com.example.data.SangamEventSummary
import com.example.data.SangamEventTimetableRow
import com.example.data.SangamEventWalletInfo
import com.example.data.SangamEventsRepository
import com.example.data.SangamOrgProfileData
import com.example.ui.sangam.EventPassBookingDialog
import com.example.ui.sangam.EventPassSuccessDialog
import com.example.ui.sangam.SangamEventDetailContent
import com.example.ui.sangam.SangamOrgEventsTabContent
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
class SangamEventsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parseEventsListHtmlExtractsFilterSuggestionsAndCards() {
        val html = """
            <h1>कार्यक्रम: @sanatan_seva_samiti</h1>
            <datalist id="orgUsernameSuggestions">
              <option value="sanatan_seva_samiti">सनातन सेवा समिति</option>
              <option value="gau_seva_dal">गौ सेवा दल</option>
            </datalist>
            <article class="card overflow-hidden flex flex-col">
              <img src="/uploads/events/katha.jpg" class="w-full h-52">
              <div class="p-4">
                <span>📅 2026-12-30</span>
                <span>🎟️ ₹151.00</span>
                <h2>श्रीमद्भागवत कथा महोत्सव</h2>
                <p>भव्य सात दिवसीय कथा एवं महाप्रसाद।</p>
                <a href="/sangam/events/42" class="btn btn-kesar">View →</a>
              </div>
            </article>
            <article class="card overflow-hidden flex flex-col">
              <div class="appbar h-28">ॐ</div>
              <div class="p-4">
                <span>📅 2027-01-05</span>
                <span>🎟️ निःशुल्क</span>
                <h2>निःशुल्क गौ पूजन शिविर</h2>
                <p>सभी भक्त सादर आमंत्रित।</p>
                <a href="/sangam/events/43" class="btn btn-kesar">View →</a>
              </div>
            </article>
        """.trimIndent()

        val parsed = SangamEventsRepository.parseEventsListHtml(html, "sanatan_seva_samiti")
        assertEquals("sanatan_seva_samiti", parsed.filterUsername)
        assertEquals(2, parsed.orgSuggestions.size)
        assertEquals("gau_seva_dal", parsed.orgSuggestions[1].username)
        assertEquals(2, parsed.events.size)

        assertEquals(42L, parsed.events[0].id)
        assertEquals("श्रीमद्भागवत कथा महोत्सव", parsed.events[0].title)
        assertEquals("2026-12-30", parsed.events[0].startDate)
        assertTrue(parsed.events[0].hasEntryPass)
        assertEquals(151.0, parsed.events[0].entryFeeInr, 0.01)
        assertTrue(parsed.events[0].bannerUrl.endsWith("/uploads/events/katha.jpg"))

        assertEquals(43L, parsed.events[1].id)
        assertFalse(parsed.events[1].hasEntryPass)
        assertEquals("निःशुल्क", parsed.events[1].feeBadgeText)
    }

    @Test
    fun parseEventDetailHtmlExtractsAllSectionsAccurately() {
        val html = """
            <div class="card overflow-hidden anchor" id="sec-info">
              <img src="/uploads/events/banner.jpg" alt="">
              <div class="p-5">
                <h1>महाकुंभ सत्संग 2026</h1>
                <p>भव्य सनातन आयोजन।</p>
                <p>📅 दिनांक: 2026-12-28 से 2026-12-30 | समय: प्रातः 9 बजे</p>
                <button onclick="openBookingModal()">🎟️ सम्मिलित हों (₹251.00)</button>
                <a href="https://youtube.com/live/abc"><span>🔴</span> YouTube Live</a>
                <div class="rounded-2xl p-4">
                  <h2>विस्तृत जानकारी</h2>
                  <p><strong>मुख्य उद्देश्य:</strong> धर्म एवं सेवा जागरण</p>
                </div>
                <table><tbody>
                  <tr><td>प्रथम दिन</td><td>09:00</td><td>कलश यात्रा</td></tr>
                </tbody></table>
                <div>
                  <h2>आयोजक एवं अतिथि मंडल</h2>
                  <a href="https://shrisanatanam.com/sangam/ram_sharma" class="border-orange-200">
                    <img src="/uploads/u/ram.jpg">
                    <div class="text-xs font-bold">मुख्य आयोजक</div>
                    <div class="font-bold text-sm">राम शर्मा</div>
                    <div class="text-xs text-stone-500">@ram_sharma</div>
                    <div class="text-xs text-stone-600">अध्यक्ष</div>
                  </a>
                  <a href="https://shrisanatanam.com/sangam/swami_ji" class="border-amber-200">
                    <img src="/shri-sanatanam-logo.png">
                    <div class="text-xs font-bold">मुख्य अतिथि</div>
                    <div class="font-bold text-sm">स्वामी जी</div>
                    <div class="text-xs text-stone-500">@swami_ji</div>
                  </a>
                  <div><strong>Mention:</strong> गौरक्षा मंच — विशेष सहयोग</div>
                </div>
                <div>📍 <strong>पूरा पता:</strong> रामघाट, उज्जैन, मध्य प्रदेश, भारत</div>
                <a href="tel:9876543210">📞 Call 9876543210</a>
                <a href="https://wa.me/9876543210">💬 WhatsApp</a>
                <a href="https://maps.google.com/?q=ujjain">🗺️ Map</a>
              </div>
            </div>
            <section id="sec-highlights">
              <div class="rounded-2xl border-l-orange-500 p-4">
                <div class="font-bold">महाआरती</div>
                <p>सायं 7 बजे भव्य दीपदान।</p>
              </div>
            </section>
            <section id="sec-posts">
              <article id="post-99" class="card">
                <a href="https://shrisanatanam.com/sangam/sanatan_seva_samiti"><img src="/uploads/org.jpg"></a>
                <a href="https://shrisanatanam.com/sangam/sanatan_seva_samiti" class="font-bold text-sm">सनातन सेवा समिति</a>
                <div class="text-xs text-stone-500">@sanatan_seva_samiti • 2026-12-25</div>
                <h3>मंच तैयारी पूर्ण</h3>
                <p>सभी व्यवस्थाएं तैयार हैं।</p>
                <img src="/uploads/post99.jpg">
                <button onclick="reactPost(99, 'like', this)">Like (<span>12</span>)</button>
                <button onclick="reactPost(99, 'namaskar', this)">नमस्कार (<span>34</span>)</button>
                <button onclick="sharePost(99, '/uploads/post99.jpg', this)">Share (<span>5</span>)</button>
              </article>
            </section>
            <section id="sec-donors">
              <div class="py-3 flex justify-between items-center">
                <div class="flex items-center"><span>🪔</span><div class="min-w-0"><span class="font-bold">अजय गुप्ता</span><span class="text-stone-500">(@ajay_g)</span></div></div>
                <span class="text-emerald-700">₹1,100.00</span>
              </div>
            </section>
            <script>
              const EVENT_ID = 77;
              const DONATION_ORG = "sanatan_seva_samiti";
              const SHARE_COVER = "/uploads/events/banner.jpg";
            </script>
        """.trimIndent()

        val d = SangamEventsRepository.parseEventDetailHtml(html)
        assertEquals(77L, d.eventId)
        assertEquals("महाकुंभ सत्संग 2026", d.title)
        assertEquals("sanatan_seva_samiti", d.donationOrgUsername)
        assertTrue(d.hasEntryPass)
        assertEquals(251.0, d.entryFeeInr, 0.01)
        assertEquals(1, d.liveLinks.size)
        assertEquals(1, d.longDescription.size)
        assertEquals(1, d.timetable.size)
        assertEquals("कलश यात्रा", d.timetable[0].title)
        assertEquals(1, d.organisers.size)
        assertEquals(1, d.guests.size)
        // Official logo placeholder filtered out from guest avatar
        assertEquals("", d.guests[0].photoUrl)
        assertEquals(1, d.mentions.size)
        assertEquals(3, d.contacts.size)
        assertEquals(1, d.highlights.size)
        assertEquals("महाआरती", d.highlights[0].title)
        assertEquals(1, d.posts.size)
        assertEquals(12, d.posts[0].likesCount)
        assertEquals(34, d.posts[0].namaskarCount)
        assertEquals(5, d.posts[0].sharesCount)
        assertEquals(1, d.donors.size)
        assertEquals("ajay_g", d.donors[0].username)
        assertEquals("₹1,100.00", d.donors[0].amountText)
    }

    @Test
    fun parseAjaxResponsesAndToggleSavePostWork() {
        val react = SangamEventsRepository.parseReactResponseJson(
            """{"ok":true,"counts":{"likes_count":13,"namaskar_count":35,"shares_count":6}}"""
        )
        assertNotNull(react)
        assertEquals(13, react!!.likesCount)

        val wallet = SangamEventsRepository.parseWalletInfoJson(
            """{"ok":true,"account_number":"SNMA21","inr_balance":500.5,"entry_fee_inr":251,"holder_name":"अजय","username":"ajay"}"""
        )
        assertNotNull(wallet)
        assertEquals("SNMA21", wallet!!.accountNumber)
        assertEquals(500.5, wallet.inrBalance, 0.01)

        val book = SangamEventsRepository.parseBookPassJson(
            """{"ok":true,"pass_id":"PASS-261225-ABCD","pass_url":"https://shrisanatanam.com/portal/event-paas/PASS-261225-ABCD"}"""
        )
        assertTrue(book.ok)
        assertEquals("PASS-261225-ABCD", book.passId)

        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val added = SangamEventsRepository.toggleSavePostId(ctx, 99L)
        assertTrue(added)
        assertTrue(SangamEventsRepository.getSavedPostIds(ctx).contains(99L))
        val removed = SangamEventsRepository.toggleSavePostId(ctx, 99L)
        assertFalse(removed)
    }

    @Test
    fun eventsListAndDetailUiRenderAllNativeSections() {
        val org = SangamOrgProfileData(username = "sanatan_seva_samiti", nameHi = "सनातन सेवा समिति")
        val listData = SangamEventListPageData(
            filterUsername = "sanatan_seva_samiti",
            headerTitle = "कार्यक्रम: @sanatan_seva_samiti",
            events = listOf(
                SangamEventSummary(
                    id = 77L,
                    title = "महाकुंभ सत्संग 2026",
                    shortDescription = "भव्य सनातन आयोजन।",
                    startDate = "2026-12-28",
                    hasEntryPass = true,
                    entryFeeInr = 251.0
                )
            )
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgEventsTabContent(
                    org = org,
                    isHi = true,
                    initialData = listData
                )
            }
        }

        composeRule.onNodeWithTag("org_events_tab_content").assertIsDisplayed()
        composeRule.onNodeWithTag("events_filter_input").assertIsDisplayed()
        composeRule.onNodeWithTag("event_card_77").assertIsDisplayed()
        composeRule.onNodeWithText("महाकुंभ सत्संग 2026").assertIsDisplayed()
    }

    @Test
    fun eventDetailContentShowsAllSectionsAndBookingDialogs() {
        val org = SangamOrgProfileData(username = "sanatan_seva_samiti", nameHi = "सनातन सेवा समिति")
        val detail = SangamEventDetail(
            eventId = 77L,
            title = "महाकुंभ सत्संग 2026",
            shortDescription = "भव्य आयोजन",
            dateLine = "📅 दिनांक: 2026-12-28",
            hasEntryPass = true,
            entryFeeInr = 251.0,
            donationOrgUsername = "sanatan_seva_samiti",
            liveLinks = listOf(SangamEventLiveLink("YouTube Live", "https://youtube.com")),
            longDescription = listOf("उद्देश्य" to "धर्म जागरण"),
            timetable = listOf(SangamEventTimetableRow("दिन 1", "09:00", "कलश यात्रा")),
            organisers = listOf(SangamEventPerson("राम शर्मा", "ram_sharma", "आयोजक")),
            highlights = listOf(SangamEventHighlight("महाआरती", "सायं 7 बजे")),
            posts = listOf(
                SangamEventPost(
                    id = 99L,
                    authorName = "सनातन सेवा समिति",
                    authorUsername = "sanatan_seva_samiti",
                    caption = "स्वागत है",
                    likesCount = 12,
                    namaskarCount = 34,
                    sharesCount = 5
                )
            ),
            donors = listOf(SangamEventDonor("अजय गुप्ता", "ajay_g", "₹1,100.00"))
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamEventDetailContent(
                    eventId = 77L,
                    fallbackOrg = org,
                    isHi = true,
                    initialDetail = detail,
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("event_detail_title").assertIsDisplayed()
        composeRule.onNodeWithTag("event_join_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("event_donate_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("event_share_btn").assertIsDisplayed()
        composeRule.onNodeWithText("महाआरती").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("event_post_like_99").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("₹1,100.00").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun bookingAndSuccessDialogsRenderProperly() {
        var confirmed = false
        composeRule.setContent {
            ShriSanatanamTheme {
                EventPassBookingDialog(
                    walletInfo = SangamEventWalletInfo(
                        ok = true,
                        accountNumber = "SNMA21",
                        inrBalance = 500.0,
                        entryFeeInr = 251.0,
                        holderName = "राम भक्त"
                    ),
                    holderName = "राम भक्त",
                    isBookingBusy = false,
                    errorMessage = null,
                    onHolderNameChange = {},
                    onCancel = {},
                    onConfirm = { confirmed = true }
                )
            }
        }
        composeRule.onNodeWithTag("event_booking_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("event_booking_confirm_btn").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun successDialogShowsExactPassUrl() {
        var openedUrl = ""
        composeRule.setContent {
            ShriSanatanamTheme {
                EventPassSuccessDialog(
                    passUrl = "https://shrisanatanam.com/portal/event-paas/PASS-123",
                    onOpenPassUrl = { openedUrl = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("event_booking_success_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("event_pass_link_btn").performClick()
        assertEquals("https://shrisanatanam.com/portal/event-paas/PASS-123", openedUrl)
    }
}
