package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.SangamFollowerPerson
import com.example.data.SangamFollowersPageData
import com.example.data.SangamFollowersRepository
import com.example.ui.sangam.SangamFollowersScreenContent
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
class SangamFollowersTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sanitizeAndBuildUrlsMatchBackendRoutes() {
        assertEquals("sanatan_seva_samiti", SangamFollowersRepository.sanitizeUsername(" @sanatan_seva_samiti! "))
        assertEquals(
            "https://shrisanatanam.com/sangam/followers/sanatan_seva_samiti",
            SangamFollowersRepository.buildFollowersUrl("@sanatan_seva_samiti")
        )
        assertEquals(
            "https://shrisanatanam.com/sangam/messages/sachchidanand_ji",
            SangamFollowersRepository.buildMessageUrl("sachchidanand_ji")
        )
    }

    @Test
    fun parseFollowersHtmlExtractsTopbarFollowersSelfAndPrioritySuggestions() {
        val html = """
            <!doctype html>
            <html>
            <body>
              <div class="topbar">
                <a class="back-btn" href="/sangam/sanatan_seva_samiti">←</a>
                <div>
                  <div class="topbar-title">सनातन सेवा समिति</div>
                  <div class="topbar-sub">3 फॉलोअर्स</div>
                </div>
              </div>

              <div id="followersList">
                <div class="person" data-id="101">
                  <a href="/sangam/ravi_sharma">
                    <img class="person-avatar" src="/uploads/profiles/ravi.jpg" alt="">
                  </a>
                  <div class="person-meta">
                    <a href="/sangam/ravi_sharma">
                      <div class="person-handle">@ravi_sharma</div>
                      <div class="person-name">रवि शर्मा</div>
                    </a>
                    <div class="person-badges">
                      <img class="badge-img" src="/assets/badges/blue_tick.png" alt="">
                      <span class="person-type">विभूति</span>
                    </div>
                  </div>
                  <button class="btn-follow" data-target="101">फॉलो</button>
                </div>

                <div class="person" data-id="102">
                  <a href="/sangam/priya_dasi">
                    <img class="person-avatar" src="/assets/shri-sanatanam-logo.png" alt="">
                  </a>
                  <div class="person-meta">
                    <a href="/sangam/priya_dasi">
                      <div class="person-handle">@priya_dasi</div>
                      <div class="person-name">प्रिया दासी</div>
                    </a>
                  </div>
                  <a class="btn-msg" href="/sangam/messages/priya_dasi">मैसेज</a>
                </div>

                <div class="person" data-id="103">
                  <a href="/sangam/self_bhakt">
                    <img class="person-avatar" src="/uploads/profiles/self.jpg" alt="">
                  </a>
                  <div class="person-meta">
                    <a href="/sangam/self_bhakt">
                      <div class="person-handle">@self_bhakt</div>
                      <div class="person-name">स्वयं भक्त</div>
                    </a>
                  </div>
                </div>
              </div>

              <div id="suggestionsList">
                <div class="person" data-id="201">
                  <a href="/sangam/sachchidanand_ji">
                    <img class="person-avatar" src="/uploads/profiles/guru.jpg" alt="">
                  </a>
                  <div class="person-meta">
                    <a href="/sangam/sachchidanand_ji">
                      <div class="person-handle">@sachchidanand_ji</div>
                      <div class="person-name">सच्चिदानन्द जी महाराज</div>
                    </a>
                    <img class="badge-img" src="/assets/badges/gold_tick.png" alt="">
                  </div>
                  <button class="btn-follow" data-target="201">फॉलो</button>
                </div>
                <div class="person" data-id="202">
                  <a href="/sangam/aachary_jaydeep_ji">
                    <img class="person-avatar" src="/uploads/profiles/jaydeep.jpg" alt="">
                  </a>
                  <div class="person-meta">
                    <a href="/sangam/aachary_jaydeep_ji">
                      <div class="person-handle">@aachary_jaydeep_ji</div>
                      <div class="person-name">आचार्य जयदीप जी</div>
                    </a>
                  </div>
                  <a class="btn-msg" href="/sangam/messages/aachary_jaydeep_ji">मैसेज</a>
                </div>
              </div>

              <script>
                const IS_LOGGED_IN = true;
              </script>
            </body>
            </html>
        """.trimIndent()

        val parsed = SangamFollowersRepository.parseFollowersHtml(html, "sanatan_seva_samiti")

        assertTrue(parsed.isLoggedIn)
        assertEquals("सनातन सेवा समिति", parsed.targetDisplayName)
        assertEquals("3 फॉलोअर्स", parsed.followersCountText)

        assertEquals(3, parsed.followers.size)

        val f0 = parsed.followers[0]
        assertEquals(101L, f0.sangamId)
        assertEquals("ravi_sharma", f0.username)
        assertEquals("रवि शर्मा", f0.displayName)
        assertTrue(f0.photoUrl.endsWith("/uploads/profiles/ravi.jpg"))
        assertTrue(f0.badgeUrl.endsWith("/assets/badges/blue_tick.png"))
        assertEquals("विभूति", f0.accountType)
        assertFalse(f0.isFollowing)
        assertFalse(f0.isSelf)

        val f1 = parsed.followers[1]
        assertEquals(102L, f1.sangamId)
        assertEquals("", f1.photoUrl) // default logo filtered out
        assertTrue(f1.isFollowing)
        assertFalse(f1.isSelf)
        assertEquals("https://shrisanatanam.com/sangam/messages/priya_dasi", f1.messageUrl)

        val f2 = parsed.followers[2]
        assertEquals(103L, f2.sangamId)
        assertTrue(f2.isSelf)
        assertFalse(f2.isFollowing)

        assertEquals(2, parsed.suggestions.size)
        assertEquals("sachchidanand_ji", parsed.suggestions[0].username)
        assertEquals("aachary_jaydeep_ji", parsed.suggestions[1].username)
        assertTrue(parsed.suggestions[1].isFollowing)
    }

    @Test
    fun followersScreenRendersRowsSuggestionsAndCallbacks() {
        var backClicked = false
        var openedUser = ""

        val sample = SangamFollowersPageData(
            targetUsername = "sanatan_seva_samiti",
            targetDisplayName = "सनातन सेवा समिति",
            followersCountText = "3 फॉलोअर्स",
            isLoggedIn = true,
            followers = listOf(
                SangamFollowerPerson(
                    sangamId = 101L,
                    username = "ravi_sharma",
                    displayName = "रवि शर्मा",
                    accountType = "विभूति",
                    isFollowing = false,
                    isSelf = false
                ),
                SangamFollowerPerson(
                    sangamId = 102L,
                    username = "priya_dasi",
                    displayName = "प्रिया दासी",
                    messageUrl = "https://shrisanatanam.com/sangam/messages/priya_dasi",
                    isFollowing = true,
                    isSelf = false
                ),
                SangamFollowerPerson(
                    sangamId = 103L,
                    username = "self_bhakt",
                    displayName = "स्वयं भक्त",
                    isFollowing = false,
                    isSelf = true
                )
            ),
            suggestions = listOf(
                SangamFollowerPerson(
                    sangamId = 201L,
                    username = "sachchidanand_ji",
                    displayName = "सच्चिदानन्द जी महाराज",
                    isFollowing = false,
                    isSelf = false
                )
            )
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamFollowersScreenContent(
                    username = "sanatan_seva_samiti",
                    fallbackDisplayName = "सनातन सेवा समिति",
                    fallbackCount = 3,
                    isHi = true,
                    initialData = sample,
                    onBackClick = { backClicked = true },
                    onOpenUser = { openedUser = it }
                )
            }
        }

        composeRule.onNodeWithTag("followers_topbar_title").assertIsDisplayed()
        composeRule.onNodeWithText("सनातन सेवा समिति").assertIsDisplayed()
        composeRule.onNodeWithText("3 फॉलोअर्स").assertIsDisplayed()

        composeRule.onNodeWithTag("follower_row_ravi_sharma").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_follow_btn_ravi_sharma").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_msg_btn_priya_dasi").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_row_self_bhakt").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_follow_btn_self_bhakt").assertDoesNotExist()
        composeRule.onNodeWithTag("follower_msg_btn_self_bhakt").assertDoesNotExist()

        composeRule.onNodeWithTag("followers_suggestions_header").assertIsDisplayed()
        composeRule.onNodeWithText("आपके लिए सुझाव").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_row_sachchidanand_ji").assertIsDisplayed()

        composeRule.onNodeWithText("@ravi_sharma").performClick()
        assertEquals("ravi_sharma", openedUser)

        composeRule.onNodeWithTag("followers_back_btn").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun followersScreenShowsEmptyStateAndSuggestionsWhenNoFollowers() {
        val emptyData = SangamFollowersPageData(
            targetUsername = "new_user",
            targetDisplayName = "नया भक्त",
            followersCountText = "0 फॉलोअर्स",
            isLoggedIn = false,
            followers = emptyList(),
            suggestions = listOf(
                SangamFollowerPerson(
                    sangamId = 201L,
                    username = "sanatan_seva_samiti",
                    displayName = "सनातन सेवा समिति",
                    isFollowing = false,
                    isSelf = false
                )
            )
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamFollowersScreenContent(
                    username = "new_user",
                    isHi = true,
                    initialData = emptyData,
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("followers_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("अभी कोई फॉलोअर नहीं है।").assertIsDisplayed()
        composeRule.onNodeWithTag("followers_suggestions_header").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_row_sanatan_seva_samiti").assertIsDisplayed()
    }

    @Test
    fun parseFollowingsHtmlAndUrlMatchFollowingsPhp() {
        assertEquals(
            "https://shrisanatanam.com/sangam/followings/sanatan_seva_samiti",
            SangamFollowersRepository.buildFollowingsUrl("@sanatan_seva_samiti")
        )

        val html = """
            <!doctype html>
            <html>
            <body>
              <div class="topbar">
                <a class="back-btn" href="/sangam/sanatan_seva_samiti">←</a>
                <div class="topbar-info">
                  <div class="topbar-title">सनातन सेवा समिति</div>
                  <div class="topbar-sub">2 फॉलोइंग</div>
                </div>
              </div>
              <div class="list" id="followingsList">
                <div class="person" data-id="301">
                  <a href="/sangam/gau_seva_dal">
                    <img class="person-avatar" src="/uploads/profiles/gau.jpg" alt="">
                  </a>
                  <div class="person-info">
                    <a href="/sangam/gau_seva_dal">
                      <div class="person-handle">@gau_seva_dal</div>
                      <div class="person-name">गौ सेवा दल</div>
                    </a>
                    <div class="person-meta">
                      <img class="badge-img" src="/assets/badges/gold.png" alt="">
                      <span class="person-type">organisation</span>
                    </div>
                  </div>
                  <a class="btn-msg" href="/sangam/messages/gau_seva_dal">मैसेज</a>
                </div>
                <div class="person" data-id="302">
                  <a href="/sangam/vedic_path">
                    <img class="person-avatar" src="/shri-sanatanam-logo.png" alt="">
                  </a>
                  <div class="person-info">
                    <a href="/sangam/vedic_path">
                      <div class="person-handle">@vedic_path</div>
                      <div class="person-name">वैदिक पथ</div>
                    </a>
                  </div>
                  <button type="button" class="btn-follow" data-target="302">फॉलो</button>
                </div>
              </div>
              <div class="list" id="suggestionsList">
                <div class="person" data-id="401">
                  <a href="/sangam/aachary_jaydeep_ji">
                    <img class="person-avatar" src="/uploads/profiles/jaydeep.jpg" alt="">
                  </a>
                  <div class="person-info">
                    <a href="/sangam/aachary_jaydeep_ji">
                      <div class="person-handle">@aachary_jaydeep_ji</div>
                      <div class="person-name">आचार्य जयदीप जी</div>
                    </a>
                  </div>
                  <button type="button" class="btn-follow" data-target="401">फॉलो</button>
                </div>
              </div>
              <script>const IS_LOGGED_IN = true;</script>
            </body>
            </html>
        """.trimIndent()

        val parsed = SangamFollowersRepository.parseFollowingsHtml(html, "sanatan_seva_samiti")
        assertTrue(parsed.isLoggedIn)
        assertEquals("सनातन सेवा समिति", parsed.targetDisplayName)
        assertEquals("2 फॉलोइंग", parsed.followersCountText)
        assertEquals(2, parsed.followers.size)
        assertEquals("gau_seva_dal", parsed.followers[0].username)
        assertTrue(parsed.followers[0].isFollowing)
        assertEquals("organisation", parsed.followers[0].accountType)
        assertEquals("vedic_path", parsed.followers[1].username)
        assertEquals("", parsed.followers[1].photoUrl)
        assertFalse(parsed.followers[1].isFollowing)
        assertEquals(1, parsed.suggestions.size)
        assertEquals("aachary_jaydeep_ji", parsed.suggestions[0].username)
    }

    @Test
    fun followingsScreenShowsFollowingsEmptyStateAndCount() {
        val emptyFollowings = SangamFollowersPageData(
            targetUsername = "new_user",
            targetDisplayName = "नया भक्त",
            followersCountText = "",
            isLoggedIn = false,
            followers = emptyList(),
            suggestions = listOf(
                SangamFollowerPerson(
                    sangamId = 201L,
                    username = "sanatan_seva_samiti",
                    displayName = "सनातन सेवा समिति"
                )
            )
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamFollowersScreenContent(
                    username = "new_user",
                    fallbackDisplayName = "नया भक्त",
                    isHi = true,
                    mode = com.example.data.SangamConnectionsMode.FOLLOWINGS,
                    initialData = emptyFollowings,
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithText("0 फॉलोइंग").assertIsDisplayed()
        composeRule.onNodeWithTag("followers_empty_state").assertIsDisplayed()
        composeRule.onNodeWithText("अभी किसी को फॉलो नहीं कर रहे।").assertIsDisplayed()
        composeRule.onNodeWithText("आपके लिए सुझाव").assertIsDisplayed()
        composeRule.onNodeWithTag("follower_row_sanatan_seva_samiti").assertIsDisplayed()
    }
}
