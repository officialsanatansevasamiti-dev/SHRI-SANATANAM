package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.example.ads.AdPlacement
import com.example.ads.SanatanamAdConfig
import com.example.ads.SanatanamAdFormatCache
import com.example.ads.SanatanamAdRules
import com.example.ads.SanatanamAppOpenManager
import com.example.ads.SanatanamInterstitialManager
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
    fun officialAdMobIdsMatchFinalConfiguration() {
        assertEquals("ca-app-pub-5402925418465544~5733222023", SanatanamAdConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-5402925418465544/5127758346", SanatanamAdConfig.APP_OPEN_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/6620083236", SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/4895938021", SanatanamAdConfig.INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/7185612915", SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/9677567395", SanatanamAdConfig.SECONDARY_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/5127758346", SanatanamAdConfig.TERTIARY_AD_UNIT_ID)
        assertEquals(60L * 1000L, SanatanamAdConfig.NAV_INTERSTITIAL_INITIAL_GRACE_MS)
        assertEquals(5L * 60L * 1000L, SanatanamAdConfig.NAV_INTERSTITIAL_COOLDOWN_MS)
        assertEquals(60L * 1000L, SanatanamAdConfig.APP_OPEN_COOLDOWN_MS)
    }

    @Test
    fun debugBuildsUseOfficialTestAdsAndReleaseUsesProductionIds() {
        assertEquals(
            SanatanamAdConfig.TEST_NATIVE_AD_UNIT_ID,
            SanatanamAdConfig.effectiveNativeAdUnitId(preferVideoTestAd = false, isDebug = true)
        )
        assertEquals(
            SanatanamAdConfig.TEST_NATIVE_VIDEO_AD_UNIT_ID,
            SanatanamAdConfig.effectiveNativeAdUnitId(preferVideoTestAd = true, isDebug = true)
        )
        assertEquals(
            SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID,
            SanatanamAdConfig.effectiveNativeAdUnitId(preferVideoTestAd = false, isDebug = false)
        )
        assertEquals(
            SanatanamAdConfig.TEST_BANNER_AD_UNIT_ID,
            SanatanamAdConfig.effectiveBannerAdUnitId(isDebug = true)
        )
        assertEquals(
            SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID,
            SanatanamAdConfig.effectiveBannerAdUnitId(isDebug = false)
        )
    }

    @Test
    fun interstitialAutoShowEnforcesFiveMinutePacing() {
        val oneMin = 60L * 1000L
        val fiveMin = 5L * 60L * 1000L
        val sessionStart = 1_000_000L

        // Blocked before 1 min initial grace
        assertFalse(
            SanatanamInterstitialManager.shouldAllowAutoShow(
                nowElapsedMs = sessionStart + 30_000L,
                sessionStartElapsedMs = sessionStart,
                lastShownElapsedMs = 0L
            )
        )
        // Allowed once 1 min initial grace completes
        assertTrue(
            SanatanamInterstitialManager.shouldAllowAutoShow(
                nowElapsedMs = sessionStart + oneMin,
                sessionStartElapsedMs = sessionStart,
                lastShownElapsedMs = 0L
            )
        )
        // Blocked within 5 min after last shown ad
        val lastShown = sessionStart + oneMin
        assertFalse(
            SanatanamInterstitialManager.shouldAllowAutoShow(
                nowElapsedMs = lastShown + 3L * 60L * 1000L,
                sessionStartElapsedMs = sessionStart,
                lastShownElapsedMs = lastShown
            )
        )
        // Allowed again after 5 min cooldown
        assertTrue(
            SanatanamInterstitialManager.shouldAllowAutoShow(
                nowElapsedMs = lastShown + fiveMin,
                sessionStartElapsedMs = sessionStart,
                lastShownElapsedMs = lastShown
            )
        )
    }

    @Test
    fun formatMismatchDetectorRecognizesAdMobErrors() {
        assertTrue(SanatanamAdFormatCache.isFormatMismatchMessage("Ad unit doesn't match format."))
        assertTrue(SanatanamAdFormatCache.isFormatMismatchMessage("Invalid ad format requested"))
        assertFalse(SanatanamAdFormatCache.isFormatMismatchMessage("No fill."))
        assertFalse(SanatanamAdFormatCache.isFormatMismatchMessage("Network error"))
    }

    @Test
    fun appOpenCacheExpiryFollowsFourHourPolicy() {
        val now = 10_000_000_000L
        val threeHoursAgo = now - (3L * 3_600_000L)
        val fiveHoursAgo = now - (5L * 3_600_000L)

        assertTrue(SanatanamAppOpenManager.isWithinExpiryWindow(threeHoursAgo, now, 4L))
        assertFalse(SanatanamAppOpenManager.isWithinExpiryWindow(fiveHoursAgo, now, 4L))
        assertFalse(SanatanamAppOpenManager.isWithinExpiryWindow(0L, now, 4L))
    }

    @Test
    fun nativePlacementRulesRespectLoadingErrorAndFourPostFrequency() {
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 3,
                totalItems = 12,
                isLoading = true
            )
        )
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 3,
                totalItems = 12,
                isError = true
            )
        )
        // Not before 4th post
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 2,
                totalItems = 12
            )
        )
        // Exactly after 4th post (index 3)
        assertTrue(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 3,
                totalItems = 12
            )
        )
        assertFalse(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 4,
                totalItems = 12
            )
        )
        // Next ad after 6 more posts (index 9)
        assertTrue(
            SanatanamAdRules.shouldShowNativeAfter(
                placement = AdPlacement.SANGAM_FEED,
                itemIndexZeroBased = 9,
                totalItems = 15
            )
        )
    }

    @Test
    fun adCenterScreenDisplaysNoticeAndInstantInterstitialAndAppOpenControls() {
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
        composeTestRule.onNodeWithTag("ad_center_app_open_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_watch_app_open_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_theme_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ad_center_refresh_button").assertIsDisplayed()
    }
}
