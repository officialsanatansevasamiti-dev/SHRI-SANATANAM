package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.SanatanamDeepLinkRouter
import com.example.data.SanatanamDeepLinkTarget
import com.example.ui.astrology.VedicAstrologyScreen
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.ShriSanatanamTheme
import android.net.Uri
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

        composeRule.onNodeWithTag("astro_lang_toggle").assertIsDisplayed().performClick()
        assertEquals(AppLanguage.EN, latestLang)
        assertTrue(composeRule.onAllNodesWithText("Vedic Astrology & Guidance").fetchSemanticsNodes().isNotEmpty())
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
