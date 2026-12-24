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

        // Escaped backslash URL also decodes cleanly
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
    fun orgRepositoryDetectsAndParsesSangthanHtmlAndJson() {
        val orgHtml = """
            <html>
            <body>
              <div class="sa-shell">
                <section class="sa-hero">
                  <img class="sa-cover" src="/uploads/org_cover.jpg" />
                  <img class="sa-logo" src="/sanatansevasamiti/sanatansevasamiti.png" />
                  <h1>सनातन सेवा समिति</h1>
                  <p class="sa-bio">धर्म, संस्कृति और सेवा का पावन संगठन।</p>
                  <div class="sa-loc">वाराणसी, उत्तर प्रदेश</div>
                  <div class="sa-stats">
                    <div><b>48</b><span>पोस्ट</span></div>
                    <div><b>1.5K</b><span>फॉलोअर्स</span></div>
                    <div><b>12</b><span>फॉलोइंग</span></div>
                  </div>
                  <a href="https://sanatansevasamiti.shrisanatanam.com/sanatan_seva_samiti">Website</a>
                  <a href="tel:+919425739360">Call</a>
                  <a href="mailto:sanatansevasamiti@shrisanatanam.com">Email</a>
                </section>
                <div class="sa-tabs" data-tab="donate" data-tab="team"></div>
                <div id="sa-posts">
                  <a class="sa-post" href="/sangam/sanatan_seva_samiti/feed/post=101">
                    <div class="sa-text-tile">जय श्री राम</div>
                  </a>
                </div>
                <div id="sa-drishyam">
                  <a class="sa-reel" href="/drishyam/202">
                    <img src="/uploads/reel202.jpg" />
                    <span class="sa-views">3.2K</span>
                  </a>
                </div>
                <section id="detailed-info"></section>
              </div>
              <script>
                const ORG = {
                  username: "sanatan_seva_samiti",
                  sangamId: 55,
                  nameHi: "सनातन सेवा समिति",
                  nameEn: "Sanatan Seva Samiti",
                  posts: 48,
                  followers: 1500,
                  following: 12,
                  isFollowing: true
                };
                const info_hindi = [{"title":"हमारा उद्देश्य","content":"सनातन धर्म और गौ सेवा का प्रचार।"}];
                const info_english = [{"title":"Our Mission","content":"Promoting Sanatan Dharma and social service."}];
              </script>
            </body>
            </html>
        """.trimIndent()

        assertTrue(SangamOrgRepository.isOrganisationProfileHtml(orgHtml))
        assertFalse(
            SangamOrgRepository.isOrganisationProfileHtml(
                "<div class=\"profile-shell\"><div id=\"section-achievements\"></div></div>"
            )
        )

        val parsed = SangamOrgRepository.parseOrgProfileHtml(orgHtml, "sanatan_seva_samiti")
        assertFalse(parsed.isUnavailable)
        assertEquals("sanatan_seva_samiti", parsed.username)
        assertEquals(55L, parsed.sangamId)
        assertEquals("सनातन सेवा समिति", parsed.nameHi)
        assertEquals("Sanatan Seva Samiti", parsed.nameEn)
        assertEquals(48, parsed.postsCount)
        assertEquals(1500, parsed.followersCount)
        assertEquals(12, parsed.followingCount)
        assertTrue(parsed.isFollowing)
        assertEquals("+919425739360", parsed.phone)
        assertEquals("sanatansevasamiti@shrisanatanam.com", parsed.email)
        assertEquals(1, parsed.recentPosts.size)
        assertEquals(101L, parsed.recentPosts.first().id)
        assertEquals(1, parsed.drishyaPosts.size)
        assertEquals(3200, parsed.drishyaPosts.first().viewsCount)
        assertEquals(1, parsed.infoBlocksHi.size)
        assertEquals("हमारा उद्देश्य", parsed.infoBlocksHi.first().title)
        assertEquals(1, parsed.infoBlocksEn.size)
        assertEquals("Our Mission", parsed.infoBlocksEn.first().title)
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
    fun orgProfileScreenRendersTabsPostsSubToggleDetailedInfoAndShareQr() {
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

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgProfileScreen(
                    org = sampleOrg,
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

        composeRule.onNodeWithTag("org_display_name").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_posts").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_events").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_donate").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_team").assertIsDisplayed()
        composeRule.onNodeWithTag("org_tab_share").assertIsDisplayed()

        // Switch Posts sub-toggle to Drishyam
        composeRule.onNodeWithTag("org_subtab_drishyam").performScrollTo().performClick()
        composeRule.onNodeWithTag("org_reels_empty").performScrollTo().assertIsDisplayed()

        // Detailed info visible
        composeRule.onNodeWithTag("org_detailed_info_section").performScrollTo().assertIsDisplayed()

        // Switch to Share tab -> real QR frame + visible profile link
        composeRule.onNodeWithTag("org_tab_share").performScrollTo().performClick()
        composeRule.onNodeWithTag("share_card_qr_frame").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("share_card_link_chip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("संगठन प्रोफ़ाइल").performScrollTo().assertIsDisplayed()
    }
}
