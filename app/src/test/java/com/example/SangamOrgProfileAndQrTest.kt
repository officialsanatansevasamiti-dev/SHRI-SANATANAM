package com.example

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.SangamOrgInfoBlock
import com.example.data.SangamOrgProfileData
import com.example.data.SangamOrgRepository
import com.example.data.SangamSuggestion
import com.example.data.SangamUserPostTile
import com.example.ui.sangam.SangamOrgProfileScreen
import com.example.ui.sangam.SangamProfileCardUtils
import com.example.ui.theme.ShriSanatanamTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.json.JSONObject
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
class SangamOrgProfileAndQrTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun decodeQrBitmap(bitmap: Bitmap): String {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        return MultiFormatReader().decode(binary, hints).text
    }

    @Test
    fun styledShareQrDecodesToExactCanonicalProfileUrlWithCenterLogo() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val logo = SangamProfileCardUtils.loadDefaultLogoBitmap(context)

        val userUrl = "https://shrisanatanam.com/sangam/ram_sharma"
        val userQrNoLogo = SangamProfileCardUtils.generateStyledShareQrBitmap(userUrl, 600, null)
        val px0 = userQrNoLogo.getPixel(0, 0)
        val pxMid = userQrNoLogo.getPixel(300, 300)
        val distinctColors = IntArray(600 * 600).also { userQrNoLogo.getPixels(it, 0, 600, 0, 0, 600, 600) }
            .toSet().size
        val noLogoRes = runCatching { decodeQrBitmap(userQrNoLogo) }
        assertTrue(
            "noLogo decode failed: ${noLogoRes.exceptionOrNull()} px0=#${Integer.toHexString(px0)} pxMid=#${Integer.toHexString(pxMid)} distinct=$distinctColors",
            noLogoRes.isSuccess && noLogoRes.getOrNull() == userUrl
        )

        val userQr = SangamProfileCardUtils.generateStyledShareQrBitmap(userUrl, 600, logo)
        val withLogoRes = runCatching { decodeQrBitmap(userQr) }
        assertTrue(
            "withLogo decode failed: ${withLogoRes.exceptionOrNull()} logo=${logo?.width}x${logo?.height}",
            withLogoRes.isSuccess && withLogoRes.getOrNull() == userUrl
        )

        val orgUrl = "https://shrisanatanam.com/sangam/sanatan_seva_samiti"
        val orgQr = SangamProfileCardUtils.generateStyledShareQrBitmap(orgUrl, 600, logo)
        assertEquals(orgUrl, decodeQrBitmap(orgQr))

        val escaped = "https:\\/\\/shrisanatanam.com\\/sangam\\/gau_seva_samiti"
        val canonical = SangamProfileCardUtils.canonicalSangamProfileUrl(escaped, "gau_seva_samiti")
        assertEquals("https://shrisanatanam.com/sangam/gau_seva_samiti", canonical)
        val escapedQr = SangamProfileCardUtils.generateStyledShareQrBitmap(canonical, 600, logo)
        assertEquals("https://shrisanatanam.com/sangam/gau_seva_samiti", decodeQrBitmap(escapedQr))
    }

    @Test
    fun canonicalSangamProfileUrlHandlesBlankAndRelativeInputs() {
        assertEquals(
            "https://shrisanatanam.com/sangam/sanatan_seva_samiti",
            SangamProfileCardUtils.canonicalSangamProfileUrl("", "sanatan_seva_samiti")
        )
        assertEquals(
            "https://shrisanatanam.com/sangam/shri_ram",
            SangamProfileCardUtils.canonicalSangamProfileUrl("/sangam/shri_ram", "shri_ram")
        )
        assertEquals(
            "https://shrisanatanam.com/sangam/krishna_bhakt",
            SangamProfileCardUtils.canonicalSangamProfileUrl("http://shrisanatanam.com/sangam/krishna_bhakt", "krishna_bhakt")
        )
    }

    @Test
    fun profilePhpHelpersNormalizeTypesAndSanitizeUsernames() {
        assertEquals("sanatan_seva.samiti-1", SangamOrgRepository.sanitizeUsername(" @sanatan_seva.samiti-1!! "))
        assertEquals("organisation", SangamOrgRepository.normalizeAccountType("organization"))
        assertEquals("organisation", SangamOrgRepository.normalizeAccountType("ORG"))
        assertEquals("user", SangamOrgRepository.normalizeAccountType("personal"))
        assertEquals("deity", SangamOrgRepository.normalizeAccountType("devalay"))
        assertEquals("deity", SangamOrgRepository.normalizeAccountType("god"))
        assertEquals("professional", SangamOrgRepository.normalizeAccountType("professional_user"))
    }

    @Test
    fun orgRepositoryDetectsAndParsesRealSangthanPhpHtml() {
        val realSangthanHtml = """
            <!DOCTYPE html>
            <html lang="hi">
            <head>
              <title>सनातन सेवा समिति — समिति | श्री सनातनम्</title>
              <meta property="og:title" content="सनातन सेवा समिति" />
              <meta property="og:image" content="/uploads/org_cover.jpg" />
            </head>
            <body>
              <div class="cover-wrap">
                <img src="/uploads/org_cover.jpg" alt="cover" />
              </div>
              <div class="avatar-wrap">
                <div class="avatar-inner">
                  <img src="/sanatansevasamiti/sanatansevasamiti.png" alt="avatar" />
                </div>
              </div>
              <h1 class="name">सनातन सेवा समिति</h1>
              <div class="handle">@sanatan_seva_samiti</div>
              <p class="bio">धर्म, संस्कृति और सेवा का पावन संगठन।<br />वाराणसी से विश्व तक।</p>
              <div class="loc"><i class="fa-solid fa-location-dot"></i> वाराणसी, उत्तर प्रदेश</div>
              <div class="stats">
                <a href="/sangam/profile/posts/sanatan_seva_samiti"><strong id="postsCount">48</strong><span>पोस्ट</span></a>
                <a href="/sangam/followers/sanatan_seva_samiti"><strong id="followerCount">1.5K</strong><span>फॉलोअर्स</span></a>
                <a href="/sangam/followings/sanatan_seva_samiti"><strong id="followingCount">12</strong><span>फॉलोइंग</span></a>
              </div>
              <div class="actions">
                <button id="followBtn" class="btn following"><span id="followText">Following</span></button>
                <a class="btn sec sa-link" href="https://sanatansevasamiti.shrisanatanam.com/sanatan_seva_samiti">वेबसाइट</a>
              </div>
              <div class="contact-row">
                <a class="chip" href="https://sanatansevasamiti.shrisanatanam.com/sanatan_seva_samiti">वेबसाइट</a>
                <a class="chip" href="tel:+919425739360">+919425739360</a>
                <a class="chip" href="mailto:sanatansevasamiti@shrisanatanam.com">ईमेल</a>
              </div>
              <div class="info-jump-wrap">समिति के बारे में विस्तृत जानकारी</div>
              <button data-tab="padadhikari">पदाधिकारी</button>
              <div id="sub-post">
                <div class="post-grid">
                  <a class="post-item" href="/sangam/sanatan_seva_samiti/feed/post=101">
                    <div class="text-tile">जय श्री राम</div>
                  </a>
                </div>
              </div>
              <div id="sub-drishyam">
                <div class="reel-grid">
                  <a class="reel-item" href="/drishyam/202">
                    <video src="/uploads/reel202.mp4#t=0.1"></video>
                    <span class="reel-views">3.2K</span>
                  </a>
                </div>
              </div>
              <div class="donation-bar"></div>
              <iframe id="donationIframe"
                data-daan="https://shrisanatanam.com/sangam/profile/daan/sanatan_seva_samiti"
                data-list="https://shrisanatanam.com/sangam/profile/daan-list/sanatan_seva_samiti"></iframe>
              <section class="info-card" id="detailed-info">
                <div class="info-block">
                  <div style="font-weight:800;color:#8a2b06;">हमारा उद्देश्य</div>
                  <div style="font-size:13.5px;">सनातन धर्म और गौ सेवा का प्रचार।</div>
                  <div class="info-imgs">
                    <img src="/uploads/info1.jpg" />
                  </div>
                </div>
              </section>
              <script>
                const SANGAM_ID = 55;
                const IS_LOGGED_IN = true;
                const LOGIN_URL = "https://shrisanatanam.com/login";
                let isFollowing = true;
                let followersCount = 1524;
              </script>
            </body>
            </html>
        """.trimIndent()

        assertTrue(SangamOrgRepository.isOrganisationProfileHtml(realSangthanHtml))
        assertFalse(
            SangamOrgRepository.isOrganisationProfileHtml(
                "<div class=\"profile-shell\"><div id=\"section-achievements\"></div></div>"
            )
        )

        val parsed = SangamOrgRepository.parseOrgProfileHtml(realSangthanHtml, "sanatan_seva_samiti")
        assertFalse(parsed.isUnavailable)
        assertEquals("sanatan_seva_samiti", parsed.username)
        assertEquals(55L, parsed.sangamId)
        assertTrue(parsed.isLoggedInServer)
        assertEquals("https://shrisanatanam.com/login", parsed.loginUrl)
        assertEquals("सनातन सेवा समिति", parsed.nameHi)
        assertTrue(parsed.bio.contains("\nवाराणसी से विश्व तक।"))
        assertEquals("वाराणसी, उत्तर प्रदेश", parsed.locationText)
        assertEquals(48, parsed.postsCount)
        assertEquals(1524, parsed.followersCount)
        assertEquals(12, parsed.followingCount)
        assertTrue(parsed.isFollowing)
        assertEquals("+919425739360", parsed.phone)
        assertEquals("sanatansevasamiti@shrisanatanam.com", parsed.email)
        assertEquals("https://sanatansevasamiti.shrisanatanam.com/sanatan_seva_samiti", parsed.websiteUrl)
        assertEquals("https://shrisanatanam.com/sangam/profile/daan/sanatan_seva_samiti", parsed.daanUrl)
        assertEquals("https://shrisanatanam.com/sangam/profile/daan-list/sanatan_seva_samiti", parsed.daanListUrl)
        assertEquals(1, parsed.recentPosts.size)
        assertEquals(101L, parsed.recentPosts.first().id)
        assertEquals("जय श्री राम", parsed.recentPosts.first().caption)
        assertEquals(1, parsed.drishyaPosts.size)
        assertEquals(202L, parsed.drishyaPosts.first().id)
        assertTrue(parsed.drishyaPosts.first().isVideo)
        assertEquals(3200, parsed.drishyaPosts.first().viewsCount)
        assertEquals(1, parsed.infoBlocksHi.size)
        assertEquals("हमारा उद्देश्य", parsed.infoBlocksHi.first().title)
        assertEquals("सनातन धर्म और गौ सेवा का प्रचार।", parsed.infoBlocksHi.first().body)
        assertEquals(1, parsed.infoBlocksHi.first().imageUrls.size)
    }

    @Test
    fun orgRepositoryDetectsUnavailableHtml() {
        val unavail = SangamOrgRepository.parseOrgProfileHtml(
            "<div>आप जिस प्रोफ़ाइल को देखना चाहते हैं वह हमारे संगम में उपलब्ध नहीं है।</div>",
            "missing_org"
        )
        assertTrue(unavail.isUnavailable)
        assertEquals("missing_org", unavail.username)
    }

    @Test
    fun padadhikariJsonParsersExtractMembersAndLocations() {
        val membersJson = JSONObject(
            """{"members":[{"name_hi":"पंडित राम शर्मा","pad_title":"राष्ट्रीय अध्यक्ष","username":"ram_sharma","district":"वाराणसी","state":"उत्तर प्रदेश"}]}"""
        )
        val members = SangamOrgRepository.parseMembersFromJson(membersJson)
        assertEquals(1, members.size)
        assertEquals("पंडित राम शर्मा", members.first().name)
        assertEquals("राष्ट्रीय अध्यक्ष", members.first().designation)
        assertEquals("ram_sharma", members.first().username)
        assertEquals("वाराणसी, उत्तर प्रदेश", members.first().location)

        val locJson = JSONObject("""{"states":[{"name":"उत्तर प्रदेश","count":24},{"name":"मध्य प्रदेश","count":18}]}""")
        val locs = SangamOrgRepository.parseLocationsFromJson(locJson)
        assertEquals(2, locs.size)
        assertEquals("उत्तर प्रदेश", locs.first().name)
        assertEquals(24, locs.first().count)
    }

    @Test
    fun orgProfileScreenRendersNativeTabsSuggestionsDetailedInfoAndShareQr() {
        val openedUsers = mutableListOf<String>()
        val sampleOrg = SangamOrgProfileData(
            username = "sanatan_seva_samiti",
            sangamId = 55L,
            nameHi = "सनातन सेवा समिति",
            nameEn = "Sanatan Seva Samiti",
            bio = "संस्कार, संस्कृति और सेवा का संगम।",
            locationText = "वाराणसी, उत्तर प्रदेश",
            postsCount = 12,
            followersCount = 2400,
            followingCount = 8,
            recentPosts = listOf(
                SangamUserPostTile(id = 1L, caption = "गौ सेवा प्रकल्प", permalink = "https://shrisanatanam.com/sangam/sanatan_seva_samiti/feed/post=1")
            ),
            drishyaPosts = emptyList(),
            infoBlocksHi = listOf(
                SangamOrgInfoBlock(title = "सेवा संकल्प", body = "हर ग्राम तक सनातन सेवा का विस्तार।")
            ),
            infoBlocksEn = listOf(
                SangamOrgInfoBlock(title = "Seva Resolve", body = "Expanding Sanatan service to every village.")
            )
        )
        val suggestions = listOf(
            SangamSuggestion(name = "गौ सेवा दल", username = "gau_seva_dal", accountId = 71L),
            SangamSuggestion(name = "संस्कृति मंच", username = "sanskriti_manch", accountId = 72L)
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgProfileScreen(
                    org = sampleOrg,
                    isLoading = false,
                    isFollowBusy = false,
                    isHi = true,
                    feedSuggestions = suggestions,
                    onBackClick = {},
                    onToggleFollow = {},
                    onOpenUser = { openedUsers.add(it) },
                    onOpenPost = {}
                )
            }
        }

        composeRule.onNodeWithTag("org_display_name").assertIsDisplayed()
        composeRule.onNodeWithTag("org_suggestions_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("org_suggestion_gau_seva_dal").performScrollTo().performClick()
        assertEquals(listOf("gau_seva_dal"), openedUsers)

        composeRule.onNodeWithTag("org_tab_posts").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_events").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_donate").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_team").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_share").assertIsDisplayed()

        // Switch Posts sub-toggle to Drishyam
        composeRule.onNodeWithTag("org_subtab_drishyam").performScrollTo().performClick()
        composeRule.onNodeWithTag("org_reels_empty").performScrollTo().assertIsDisplayed()

        // Events tab is pure native (no WebView)
        composeRule.onNodeWithTag("org_tab_events").performScrollTo().performClick()
        composeRule.onNodeWithTag("org_events_tab_content").performScrollTo().assertIsDisplayed()

        // Detailed info visible below native tab content
        composeRule.onNodeWithTag("org_detailed_info_section").performScrollTo().assertIsDisplayed()

        // Donate tab has native sub-toggles (no WebView)
        composeRule.onNodeWithTag("org_tab_donate").performScrollTo().performClick()
        composeRule.onNodeWithTag("org_daan_page_native").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("org_subtab_daan_list").performScrollTo().performClick()
        composeRule.onNodeWithTag("org_daan_list_native").performScrollTo().assertIsDisplayed()

        // Team tab is pure native (no WebView toggle)
        composeRule.onNodeWithTag("org_tab_team").performScrollTo().performClick()
        composeRule.onNodeWithTag("org_team_search_input").performScrollTo().assertIsDisplayed()

        // Share tab -> real QR frame + visible profile link
        composeRule.onNodeWithTag("org_tab_share").performScrollTo().performClick()
        composeRule.onNodeWithTag("share_card_qr_frame").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("share_card_link_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("संगठन प्रोफ़ाइल").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun orgProfileScreenShowsUnavailableSoftCard() {
        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgProfileScreen(
                    org = SangamOrgProfileData(username = "unknown_samiti", isUnavailable = true, isFromServer = true),
                    isLoading = false,
                    isFollowBusy = false,
                    isHi = true,
                    onBackClick = {},
                    onToggleFollow = {},
                    onOpenUser = {},
                    onOpenPost = {}
                )
            }
        }
        composeRule.onNodeWithTag("org_profile_unavailable").assertIsDisplayed()
        composeRule.onNodeWithTag("org_unavailable_search_btn").assertIsDisplayed()
    }
}
