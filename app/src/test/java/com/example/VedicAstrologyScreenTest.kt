package com.example

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.SanatanamDeepLinkRouter
import com.example.data.SanatanamDeepLinkTarget
import com.example.data.VedicAstrologyRepository
import com.example.ui.astrology.VedicAstrologyScreen
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VedicAstrologyScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersHindiAndTogglesToEnglishCleanly() {
        var latestLang = AppLanguage.HI
        composeRule.setContent {
            ShriSanatanamTheme {
                VedicAstrologyScreen(
                    initialLanguage = AppLanguage.HI,
                    onLanguageChange = { latestLang = it },
                    onBackClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("vedic_astrology_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("वैदिक एस्ट्रोलॉजी एंड गाइडेंस").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("astro_panchang_card").assertIsDisplayed()

        composeRule.onNodeWithTag("astro_lang_en").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.EN, latestLang)
        assertTrue(composeRule.onAllNodesWithText("VEDIC ASTROLOGY & GUIDANCE").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun parsesRenderSlideshowHtmlOutputAccurately() {
        val sampleHtml = """
            <div class="ssw" id="ssSlot">
              <div class="ss-wrap" id="ss_2_abc123" style="max-width:1200px;aspect-ratio:1200/500;">
                <div class="ss-track">
                  <div class="ss-slide" style="aspect-ratio:1200/500;">
                    <a class="ss-link" href="/astrology/panchang">
                      <img src="media/slideshow/astro1.jpg" alt="Sanatan Panchang">
                    </a>
                  </div>
                  <div class="ss-slide" style="aspect-ratio:1200/500;">
                    <img src="https://shrisanatanam.com/media/slideshow/astro2.jpg" alt="Kundali">
                  </div>
                </div>
              </div>
              <script>window.initSanatanamSlider("ss_2_abc123",4500);</script>
            </div>
            <section class="hero" id="home"></section>
        """.trimIndent()

        val parsed = VedicAstrologyRepository.parseSlideshowHtml(sampleHtml)
        assertEquals(2, parsed.slides.size)
        assertEquals(2.4f, parsed.aspectRatio, 0.01f)
        assertEquals(4500L, parsed.autoplayMs)
        assertEquals("https://shrisanatanam.com/media/slideshow/astro1.jpg", parsed.slides[0].imageUrl)
        assertEquals("https://shrisanatanam.com/astrology/panchang", parsed.slides[0].linkUrl)
        assertEquals("Sanatan Panchang", parsed.slides[0].caption)
        assertEquals("https://shrisanatanam.com/media/slideshow/astro2.jpg", parsed.slides[1].imageUrl)
    }

    @Test
    fun deepLinksRouteToVedicAstrologyScreen() {
        assertEquals(
            SanatanamDeepLinkTarget.VedicAstrology,
            SanatanamDeepLinkRouter.parseUri(Uri.parse("sanatanam://vedic-astrology"))
        )
        assertEquals(
            SanatanamDeepLinkTarget.VedicAstrology,
            SanatanamDeepLinkRouter.parseUri(Uri.parse("https://shrisanatanam.com/vedic-astrology-&-guidance/"))
        )
        assertEquals(
            SanatanamDeepLinkTarget.VedicAstrology,
            SanatanamDeepLinkRouter.parseUri(Uri.parse("https://shrisanatanam.com/vedic-astrology-%26-guidance/index.php"))
        )
    }
}
