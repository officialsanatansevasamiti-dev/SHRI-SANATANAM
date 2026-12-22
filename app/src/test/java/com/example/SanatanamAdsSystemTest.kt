package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.ads.AdPlacement
import com.example.ads.SanatanamAdConfig
import com.example.ads.SanatanamAdRules
import com.example.ui.adcenter.AdCenterScreen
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
@Config(sdk = [36])
class SanatanamAdsSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun officialAdMobIdsMatchUserConfiguration() {
        assertEquals("ca-app-pub-5402925418465544~9818309832", SanatanamAdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-5402925418465544/3869501660", SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/8331636647", SanatanamAdConfig.INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/3587585586", SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID)
    }

    @Test
    fun nativePlacementRulesRespectLoadingErrorAndFrequency() {
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 3,
                totalItems = 10,
                isLoading = true
            )
        )
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 3,
                totalItems = 10,
                isError = true
            )
        )
        assertTrue(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 3,
                totalItems = 10
            )
        )
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 4,
                totalItems = 10
            )
        )
        assertTrue(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 9,
                totalItems = 12
            )
        )
    }

    @Test
    fun adCenterScreenDisplaysNoticeAndInstantInterstitialControls() {
        composeTestRule.setContent {
            ShriSanatanamTheme {
                AdCenterScreen(
                    onBackClick = {},
                    autoLoad = false
                )
            }
        }

        composeTestRule.onNodeWithTag("ad_center_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_policy_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_interstitial_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_watch_interstitial_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_theme_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_refresh_button").assertIsDisplayed()
    }
}
