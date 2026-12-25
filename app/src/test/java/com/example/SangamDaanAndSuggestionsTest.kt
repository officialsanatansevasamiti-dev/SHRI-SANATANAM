package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.SangamDaanPageData
import com.example.data.SangamDaanRepository
import com.example.data.SangamOrgProfileData
import com.example.data.SangamParsers
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.data.SangamStoryUser
import com.example.data.SangamSuggestion
import com.example.data.isRealProfilePhotoUrl
import com.example.ui.sangam.SangamOrgDaanCard
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
class SangamDaanAndSuggestionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildDaanUrlSanitizesSlugAndSupportsEventId() {
        assertEquals(
            "https://shrisanatanam.com/sangam/profile/daan/sanatan_seva-1",
            SangamDaanRepository.buildDaanUrl(" @sanatan_seva-1!! ")
        )
        assertEquals(
            "https://shrisanatanam.com/sangam/profile/daan/sanatan_seva/42",
            SangamDaanRepository.buildDaanUrl("sanatan_seva", 42L)
        )
    }

    @Test
    fun parseDaanPageHtmlExtractsBannerEventAndLoggedInState() {
        val html = """
            <!DOCTYPE html>
            <html lang="hi">
            <body>
              <div class="daan-card">
                <div class="org-banner">
                  <div class="avatar-box">
                    <img src="/uploads/org_real_dp.jpg" alt="org" />
                  </div>
                  <div class="org-name">सनातन सेवा समिति</div>
                  <div class="org-sub">दान · सेवा · समर्पण</div>
                  <div class="event-tag">कार्यक्रम: विशाल अन्नक्षेत्र 2026</div>
                </div>
                <form class="daan-form" id="form-dhan"></form>
                <div class="info-block">
                  <h3>विशाल अन्नक्षेत्र 2026</h3>
                  <div>प्रतिदिन 500 संतों का भोजन प्रसाद।</div>
                  <hr />
                  <p>सभी दान <strong>गौ एवं अन्न सेवा</strong> में उपयोग होते हैं।</p>
                </div>
              </div>
              <footer>SHRI SANATANAM · Sanatan Seva Samiti</footer>
            </body>
            </html>
        """.trimIndent()

        val parsed = SangamDaanRepository.parseDaanPageHtml(html, "sanatan_seva_samiti", eventId = 7L)
        assertTrue(parsed.isFromServer)
        assertTrue(parsed.isLoggedIn)
        assertEquals(7L, parsed.eventId)
        assertEquals("सनातन सेवा समिति", parsed.orgNameHi)
        assertEquals("Sanatan Seva Samiti", parsed.orgNameEn)
        assertEquals("https://shrisanatanam.com/uploads/org_real_dp.jpg", parsed.orgPhotoUrl)
        assertEquals("विशाल अन्नक्षेत्र 2026", parsed.eventTitle)
        assertTrue(parsed.eventInfoText.contains("500 संतों"))
        assertTrue(parsed.donationInfoText.contains("गौ एवं अन्न सेवा"))
    }

    @Test
    fun parseDaanPageHtmlDetectsLoginPromptWhenLoggedOut() {
        val html = """
            <div class="org-banner">
              <div class="org-name">काशी धर्म मंच</div>
            </div>
            <div class="login-prompt">
              <p>दान करने के लिए कृपया लॉगिन करें</p>
              <a href="/login">लॉगिन करें →</a>
            </div>
            <div class="info-block">
              <div class="info-empty">कोई विशेष जानकारी उपलब्ध नहीं है।</div>
            </div>
        """.trimIndent()

        val parsed = SangamDaanRepository.parseDaanPageHtml(html, "kashi_dharma")
        assertFalse(parsed.isLoggedIn)
        assertEquals("काशी धर्म मंच", parsed.orgNameHi)
        assertTrue(parsed.donationInfoText.contains("कोई विशेष जानकारी"))
    }

    @Test
    fun parseDaanSubmitResponseHandlesDhanAnnSevaAndErrors() {
        val dhan = SangamDaanRepository.parseDaanSubmitResponse(
            """{"ok":true,"msg":"धन दान सफल! ₹501 वॉलेट से ट्रांसफर हुआ।","code":"DAAN-DHAN-9901","new_balance":1499.50}"""
        )
        assertTrue(dhan.ok)
        assertEquals("DAAN-DHAN-9901", dhan.requestCode)
        assertEquals(1499.50, dhan.newBalance ?: -1.0, 0.001)
        assertFalse(dhan.requiresLogin)

        val ann = SangamDaanRepository.parseDaanSubmitResponse(
            """{"ok":true,"msg":"अन्न दान अनुरोध भेज दिया गया।","code":"DAAN-ANN-4412"}"""
        )
        assertTrue(ann.ok)
        assertEquals("DAAN-ANN-4412", ann.requestCode)
        assertNull(ann.newBalance)

        val loginErr = SangamDaanRepository.parseDaanSubmitResponse(
            """{"ok":false,"msg":"कृपया पहले लॉगिन करें।"}"""
        )
        assertFalse(loginErr.ok)
        assertTrue(loginErr.requiresLogin)
    }

    @Test
    fun parseSuggestionsFromHtmlHandlesNestedDivsAndDataSrcRealPhotos() {
        val html = """
            <div class="suggest-card">
              <div class="avatar-outer">
                <div class="avatar-inner">
                  <img data-src="/uploads/users/pandit_ram.jpg" alt="Ram" />
                </div>
              </div>
              <div class="meta">
                <a href="/sangam/pandit_ram">पंडित राम शर्मा</a>
                <span>सुझाव</span>
              </div>
              <button data-id="101">फॉलो</button>
            </div>
            <div class="suggest-card">
              <div class="avatar-outer">
                <img src="/uploads/users/ganga_aarti.jpg" alt="Ganga" />
              </div>
              <div class="meta">
                <a href="https://shrisanatanam.com/sangam/ganga_aarti">गंगा आरती ट्रस्ट</a>
                <span>सुझाव</span>
              </div>
            </div>
        """.trimIndent()

        val list = SangamParsers.parseSuggestionsFromHtml(html)
        assertEquals(2, list.size)
        assertEquals("pandit_ram", list[0].username)
        assertEquals("https://shrisanatanam.com/uploads/users/pandit_ram.jpg", list[0].photo)
        assertEquals("ganga_aarti", list[1].username)
        assertEquals("https://shrisanatanam.com/uploads/users/ganga_aarti.jpg", list[1].photo)
    }

    @Test
    fun mergeUnlimitedSuggestionsKeepsAllUniqueCreatorsAndUpgradesPhotos() {
        val existing = listOf(
            SangamSuggestion(name = "राम", username = "ram_ji", photo = "https://shrisanatanam.com/assets/shri-sanatanam-logo.png"),
            SangamSuggestion(name = "सीता", username = "sita_ji", photo = "https://shrisanatanam.com/uploads/sita.jpg")
        )
        val posts = listOf(
            SangamPost(
                id = 1L,
                owner = SangamPostOwner(id = 10L, username = "ram_ji", name = "राम जी", photo = "https://shrisanatanam.com/uploads/ram_real.jpg"),
                caption = "जय श्री राम"
            ),
            SangamPost(
                id = 2L,
                owner = SangamPostOwner(id = 11L, username = "hanuman_bhakt", name = "हनुमान भक्त", photo = "https://shrisanatanam.com/uploads/hanuman.jpg"),
                caption = "जय बजरंगबली"
            ),
            SangamPost(
                id = 3L,
                owner = SangamPostOwner(id = 12L, username = "self_user", name = "Self", photo = "https://shrisanatanam.com/uploads/self.jpg"),
                caption = "Self post"
            ),
            SangamPost(
                id = 4L,
                owner = SangamPostOwner(id = 13L, username = "kashi_vishwanath", name = "काशी विश्वनाथ", photo = "https://shrisanatanam.com/uploads/kashi.jpg"),
                caption = "हर हर महादेव"
            )
        )
        val stories = listOf(
            SangamStoryUser(accountId = 14L, username = "vrindavan_dham", name = "वृन्दावन धाम", photo = "https://shrisanatanam.com/uploads/vrindavan.jpg")
        )

        val merged = SangamParsers.mergeUnlimitedSuggestions(
            existing = existing,
            incoming = emptyList(),
            posts = posts,
            stories = stories,
            excludeUsername = "self_user"
        )

        assertTrue("Expected > 2 suggestions, got ${merged.size}", merged.size >= 5)
        assertFalse(merged.any { it.username == "self_user" })
        val ram = merged.first { it.username == "ram_ji" }
        assertTrue(isRealProfilePhotoUrl(ram.photo))
        assertEquals("https://shrisanatanam.com/uploads/ram_real.jpg", ram.photo)
    }

    @Test
    fun parseStoriesArrayExtractsRealCoverAndVideoThumbAndIgnoresLogo() {
        val rawJson = """
            [
              {
                "user_id": 15,
                "username": "ayodhya_dham",
                "name": "अयोध्या धाम",
                "photo": "/uploads/shri-sanatanam-logo.png",
                "stories": [
                  {
                    "id": 901,
                    "type": "video",
                    "src": "/uploads/story_aarti.mp4",
                    "poster": "/uploads/story_aarti_cover.jpg"
                  }
                ]
              }
            ]
        """.trimIndent()

        val stories = SangamParsers.parseStoriesArray(rawJson)
        assertEquals(1, stories.size)
        assertEquals("", stories[0].photo)
        assertEquals("https://shrisanatanam.com/uploads/story_aarti_cover.jpg", stories[0].slides[0].resolvedThumb)
        assertEquals("https://shrisanatanam.com/uploads/story_aarti_cover.jpg", stories[0].slides[0].resolvedCoverOrThumb)
    }

    @Test
    fun daanCardSwitchesTabsAndShowsWalletBalanceAndLoginPrompt() {
        val org = SangamOrgProfileData(
            username = "sanatan_seva_samiti",
            nameHi = "सनातन सेवा समिति",
            nameEn = "Sanatan Seva Samiti"
        )
        val loggedInData = SangamDaanPageData(
            orgUsername = "sanatan_seva_samiti",
            orgNameHi = "सनातन सेवा समिति",
            orgNameEn = "Sanatan Seva Samiti",
            eventTitle = "दीपोत्सव सेवा",
            eventInfoText = "अयोध्या दीप दान महाअभियान।",
            donationInfoText = "दान रसीद तुरंत उपलब्ध है।",
            isLoggedIn = true,
            walletBalanceInr = 1250.0,
            isFromServer = true
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgDaanCard(
                    org = org,
                    isHi = true,
                    initialData = loggedInData
                )
            }
        }

        composeRule.onNodeWithTag("org_daan_page_native").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_wallet_balance_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_amount_input").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_submit_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("daan_tab_ann").performClick()
        composeRule.onNodeWithTag("daan_item_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_unit_kg").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_unit_g").assertIsDisplayed()

        composeRule.onNodeWithTag("daan_tab_seva").performClick()
        composeRule.onNodeWithTag("daan_seva_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_info_block").assertIsDisplayed()
    }

    @Test
    fun daanCardShowsLoginPromptWhenLoggedOut() {
        var loginClicked = false
        val org = SangamOrgProfileData(username = "kashi_mandal", nameHi = "काशी मंडल")
        val loggedOutData = SangamDaanPageData(
            orgUsername = "kashi_mandal",
            orgNameHi = "काशी मंडल",
            isLoggedIn = false,
            isFromServer = true
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgDaanCard(
                    org = org,
                    isHi = true,
                    initialData = loggedOutData,
                    onRequireLogin = { loginClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("daan_login_prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_login_btn").performClick()
        assertTrue(loginClicked)
    }
}
