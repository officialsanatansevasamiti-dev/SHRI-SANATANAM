package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.SangamRoyalIdCardData
import com.example.data.SangamUserPostTile
import com.example.data.SangamUserProfileData
import com.example.data.SangamUserProfileRepository
import com.example.data.SangamUserSuggestionItem
import com.example.data.formatSangamCount
import com.example.data.formatSssId
import com.example.ui.sangam.SangamUserProfileScreen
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
class SangamUserProfileTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun formatHelpersMatchUserPhpRules() {
        assertEquals("SSS 00 00 001", formatSssId("SSS-000001"))
        assertEquals("SSS 12 34 567", formatSssId("SSS1234567"))
        assertEquals("SSS — — —", formatSssId(""))
        assertEquals("1K", formatSangamCount(1000))
        assertEquals("1.2K", formatSangamCount(1240))
        assertEquals("1.5M", formatSangamCount(1_500_000))
        assertEquals("42", formatSangamCount(42))
    }

    @Test
    fun parseUserProfileHtmlExtractsIdentityPillsOrgSuggestionsAndGrids() {
        val html = """
            <html>
            <body>
              <div class="profile-shell">
                <img class="frame-overlay" src="/uploads/frames/gold.png" />
                <span class="frame-ribbon">संस्थापक</span>
                <h1 id="profileName">राम शर्मा</h1>
                <span class="verified-badge"><img src="/uploads/badges/verified.png" /></span>
                <div class="details">
                  <span>सदस्यता: आजीवन सदस्य</span>
                  <span class="pad">पद: जिला अध्यक्ष</span>
                  <span class="id">SSS-000108</span>
                </div>
                <p class="bio">सनातन धर्म और सेवा के प्रति समर्पित।</p>
                <div class="location-pill">वाराणसी, उत्तर प्रदेश</div>
                <a class="org-card" href="/sangam/sanatan_seva_samiti">
                  <img class="org-logo" src="/sanatansevasamiti/sanatansevasamiti.png" />
                  <div class="org-name">Sanatan Seva Samiti</div>
                  <div class="org-tag">सेवा ही परम धर्म</div>
                </a>
                <div class="suggestions">
                  <a class="suggest-card" href="/sangam/sita_devi">
                    <img src="/uploads/sita.jpg" />
                    <div class="suggest-name">सीता देवी</div>
                    <div class="suggest-handle">@sita_devi</div>
                  </a>
                </div>
                <nav class="section-nav"></nav>
                <div id="section-posts">
                  <a class="post-item" href="/sangam/feed.php?post=501" title="प्रातः दर्शन">
                    <img src="/uploads/p501.jpg" />
                    <div class="post-overlay">जय श्री राम</div>
                  </a>
                </div>
                <!-- DRISHYAM -->
                <div id="section-reels">
                  <a class="reel-item" href="/sangam/drishyam/77">
                    <img src="/uploads/r77.jpg" />
                    <span class="reel-views">2.5K</span>
                  </a>
                </div>
                <!-- ACHIEVEMENTS -->
                <div id="section-achievements"></div>
              </div>
              <script>
                const PROFILE = {
                  username: "ram_sharma",
                  nameHi: "राम शर्मा",
                  nameEn: "Ram Sharma",
                  profileUrl: "https://shrisanatanam.com/sangam/ram_sharma",
                  cover: "/uploads/cover.jpg",
                  avatar: "/uploads/avatar.jpg",
                  posts: 12,
                  followers: 1500,
                  following: 34,
                  sangamId: 99,
                  isOwn: false
                };
                let isFollowing = true;
              </script>
            </body>
            </html>
        """.trimIndent()

        val parsed = SangamUserProfileRepository.parseUserProfileHtml(html, "ram_sharma")
        assertFalse(parsed.isUnavailable)
        assertEquals("ram_sharma", parsed.username)
        assertEquals("राम शर्मा", parsed.nameHi)
        assertEquals("Ram Sharma", parsed.nameEn)
        assertEquals(12, parsed.postsCount)
        assertEquals(1500, parsed.followersCount)
        assertEquals(34, parsed.followingCount)
        assertEquals(99L, parsed.sangamId)
        assertTrue(parsed.isFollowing)
        assertEquals("आजीवन सदस्य", parsed.membershipLabel)
        assertEquals("जिला अध्यक्ष", parsed.padTitle)
        assertEquals("SSS-000108", parsed.sssId)
        assertEquals("संस्थापक", parsed.frameRibbon)
        assertEquals("वाराणसी, उत्तर प्रदेश", parsed.locationText)
        assertEquals("Sanatan Seva Samiti", parsed.orgName)
        assertEquals(1, parsed.suggestions.size)
        assertEquals("sita_devi", parsed.suggestions.first().username)
        assertEquals(1, parsed.recentPosts.size)
        assertEquals(501L, parsed.recentPosts.first().id)
        assertEquals(1, parsed.drishyaPosts.size)
        assertEquals(77L, parsed.drishyaPosts.first().id)
        assertEquals(2500, parsed.drishyaPosts.first().viewsCount)
    }

    @Test
    fun parseUserProfileHtmlDetectsUnavailablePage() {
        val unavailableHtml = "<html><body><h1>Profile Unavailable</h1><p>आप जिस प्रोफ़ाइल को देखना चाहते हैं वह हमारे संगम में उपलब्ध नहीं है।</p></body></html>"
        val parsed = SangamUserProfileRepository.parseUserProfileHtml(unavailableHtml, "unknown_devotee")
        assertTrue(parsed.isUnavailable)
        assertEquals("unknown_devotee", parsed.username)
    }

    @Test
    fun parseIdCardHtmlHandlesUnlockedAndExpiredStates() {
        val unlockedHtml = """
            <div id="frontCard" class="vip-card-exact">
              <img alt="Sangathan" src="/sanatansevasamiti/sanatansevasamiti.png" />
              <img alt="Profile" src="/uploads/u1.jpg" />
              <div class="font-cinzel text-[15px]">Sanatan Seva Samiti</div>
              <h3 class="gold-foil-text">राम शर्मा</h3>
              <div class="designation-plaque"><div>पद</div><div>जिला अध्यक्ष</div></div>
              <div class="engraved-id-plaque"><span class="font-cinzel">SSS 00 00 108</span></div>
              <i class="fa-location-dot"></i><span>वाराणसी</span>
              <div>आजीवन सदस्यता</div>
            </div>
            <!-- ====== BACK -->
            <script>const QR_TARGET_URL = "https:\/\/shrisanatanam.com\/sangam\/ram_sharma";</script>
        """.trimIndent()

        val unlocked = SangamUserProfileRepository.parseIdCardHtml(unlockedHtml, "ram_sharma")
        assertNotNull(unlocked)
        assertFalse(unlocked!!.isCardLocked)
        assertEquals("none", unlocked.lockReason)
        assertEquals("LIFETIME", unlocked.expiryDisplay)
        assertEquals("https://shrisanatanam.com/sangam/ram_sharma", unlocked.qrTargetUrl)
        assertEquals("राम शर्मा", unlocked.fullName)
        assertEquals("जिला अध्यक्ष", unlocked.designation)
        assertEquals("SSS 00 00 108", unlocked.sssId)

        val lockedHtml = unlockedHtml.replace(
            "<div>आजीवन सदस्यता</div>",
            "<div class=\"lock-overlay\">सदस्यता समाप्त हो गई है</div>"
        )
        val locked = SangamUserProfileRepository.parseIdCardHtml(lockedHtml, "ram_sharma")
        assertNotNull(locked)
        assertTrue(locked!!.isCardLocked)
        assertEquals("expired", locked.lockReason)
        assertEquals("EXPIRED", locked.expiryDisplay)
    }

    @Test
    fun userProfileScreenSwitchesAllFiveTabsAndShowsExactEmptyAchievementsText() {
        val sampleProfile = SangamUserProfileData(
            username = "ram_sharma",
            sangamId = 101L,
            nameHi = "राम शर्मा",
            nameEn = "Ram Sharma",
            membershipLabel = "आजीवन सदस्य",
            padTitle = "सदस्य",
            sssId = "SSS-000108",
            bio = "धर्मो रक्षति रक्षितः",
            locationText = "अयोध्या, उत्तर प्रदेश",
            postsCount = 1,
            followersCount = 1200,
            followingCount = 15,
            isOwnProfile = true,
            orgName = "Sanatan Seva Samiti",
            orgTagline = "सेवा ही परम धर्म",
            suggestions = listOf(
                SangamUserSuggestionItem(name = "सीता देवी", username = "sita_devi")
            ),
            recentPosts = listOf(
                SangamUserPostTile(id = 1L, caption = "सुप्रभात दर्शन", permalink = "https://shrisanatanam.com/sangam/feed.php?post=1")
            ),
            drishyaPosts = emptyList(),
            idCardData = SangamRoyalIdCardData(
                username = "ram_sharma",
                fullName = "राम शर्मा",
                designation = "जिला अध्यक्ष",
                sssId = "SSS 00 00 108",
                location = "अयोध्या",
                isLifetime = true
            )
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamUserProfileScreen(
                    username = "ram_sharma",
                    profile = sampleProfile,
                    isLoading = false,
                    errorMessage = null,
                    isFollowBusy = false,
                    isHi = true,
                    onBackClick = {},
                    onRetry = {},
                    onToggleFollow = {},
                    onOpenDashboard = {},
                    onOpenSearch = {},
                    onOpenUser = {},
                    onOpenPost = {}
                )
            }
        }

        composeRule.onNodeWithTag("profile_display_name").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_post_1").performScrollTo().assertIsDisplayed()

        // Switch to Reels tab -> shows empty Drishyam message
        composeRule.onNodeWithTag("profile_tab_reels").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_reels_empty").performScrollTo().assertIsDisplayed()

        // Switch to Achievements tab -> MUST show exact required empty message
        composeRule.onNodeWithTag("profile_tab_achievements").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_achievements_empty").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("अभी कोई उपलब्धता प्राप्त नहीं की है").performScrollTo().assertIsDisplayed()

        // Switch to ID Card tab -> flip button works
        composeRule.onNodeWithTag("profile_tab_idcard").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_id_card_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("id_card_flip_btn").performScrollTo().performClick()

        // Switch to Share tab -> shows MY PROFILE QR card
        composeRule.onNodeWithTag("profile_tab_share").performScrollTo().performClick()
        composeRule.onNodeWithTag("profile_share_card_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("MY PROFILE QR").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun userProfileScreenRendersUnavailableSoftCard() {
        var searchClicked = false
        composeRule.setContent {
            ShriSanatanamTheme {
                SangamUserProfileScreen(
                    username = "missing_user",
                    profile = SangamUserProfileData(username = "missing_user", isUnavailable = true),
                    isLoading = false,
                    errorMessage = null,
                    isFollowBusy = false,
                    isHi = true,
                    onBackClick = {},
                    onRetry = {},
                    onToggleFollow = {},
                    onOpenDashboard = {},
                    onOpenSearch = { searchClicked = true },
                    onOpenUser = {},
                    onOpenPost = {}
                )
            }
        }

        composeRule.onNodeWithTag("profile_unavailable_card").assertIsDisplayed()
        composeRule.onNodeWithText("यह प्रोफ़ाइल उपलब्ध नहीं है").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_unavailable_search_btn").performClick()
        assertTrue(searchClicked)
    }
}
