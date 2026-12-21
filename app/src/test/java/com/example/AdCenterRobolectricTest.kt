package com.example

import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdCenterManager
import com.example.ads.AdCenterNativeTemplate
import com.example.ads.AdConfig
import com.example.ads.AdController
import com.example.ads.AdFormat
import com.example.ads.AdMobConfiguration
import com.example.ads.AdMobManager
import com.example.ads.AdPlacement
import com.example.ads.NativeAdSlotState
import com.example.data.DashboardProfile
import com.example.ui.adcenter.AdCenterScreen
import com.example.ui.dashboard.ShriSanatanamDrawerSheet
import com.example.ui.theme.ShriSanatanamTheme
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAdView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AdCenterRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        AdController.resetForTest(AdConfig(useTestMode = true))
        AdCenterManager.resetForTest()
    }

    @After
    fun tearDown() {
        AdCenterManager.resetForTest()
        AdController.resetForTest()
    }

    @Test
    fun allFiveAdCenterNativeLayoutsInflateWithRequiredAssets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val templates = AdCenterNativeTemplate.entries
        assertEquals(5, templates.size)
        // Each template must have a strictly unique slot key (never duplicating one NativeAd)
        assertEquals(5, templates.map { it.slotKey }.toSet().size)
        assertEquals(5, templates.map { it.layoutRes }.toSet().size)

        templates.forEach { template ->
            val inflated = LayoutInflater.from(context)
                .inflate(template.layoutRes, null, false) as NativeAdView

            assertNotNull("${template.name} missing badge", inflated.findViewById<TextView>(R.id.native_ad_badge))
            assertNotNull("${template.name} missing headline", inflated.findViewById<TextView>(R.id.native_ad_headline))
            assertNotNull("${template.name} missing body", inflated.findViewById<TextView>(R.id.native_ad_body))
            assertNotNull("${template.name} missing advertiser", inflated.findViewById<TextView>(R.id.native_ad_advertiser))
            assertNotNull("${template.name} missing icon", inflated.findViewById<ImageView>(R.id.native_ad_icon))
            assertNotNull("${template.name} missing stars", inflated.findViewById<RatingBar>(R.id.native_ad_stars))
            assertNotNull("${template.name} missing store", inflated.findViewById<TextView>(R.id.native_ad_store))
            assertNotNull("${template.name} missing price", inflated.findViewById<TextView>(R.id.native_ad_price))
            assertNotNull("${template.name} missing cta", inflated.findViewById<Button>(R.id.native_ad_cta))

            if (template.showMediaView) {
                assertNotNull(
                    "${template.name} missing MediaView",
                    inflated.findViewById<MediaView>(R.id.native_ad_media)
                )
            }
        }
    }

    @Test
    fun adCenterAdUnitResolutionMatchesOfficialTestAndProductionIds() {
        AdController.setTestMode(true)
        assertEquals(
            AdMobManager.TEST_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.AD_CENTER)
        )
        assertEquals(
            AdMobConfiguration.TEST_BANNER_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.AD_CENTER, AdFormat.BANNER)
        )

        AdController.setTestMode(false)
        assertEquals(
            AdMobManager.PRODUCTION_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.AD_CENTER)
        )
        assertEquals(
            AdMobConfiguration.PRODUCTION_HOME_BANNER_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.AD_CENTER, AdFormat.BANNER)
        )
        assertEquals(5, AdController.maxNativeAdsFor(AdPlacement.AD_CENTER))
    }

    @Test
    fun adCenterManagerDeduplicatesAndEnforcesCooldownAndConsent() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Initial batch load starts all 5 distinct slots
        assertTrue(
            AdCenterManager.loadAvailableAds(
                context = context,
                forceManualRefresh = false,
                nowMillis = 10_000L,
                dispatchLoader = false
            )
        )
        assertTrue(AdCenterManager.anyLoading())
        assertEquals(5, AdCenterManager.slotStates.value.size)

        // Concurrent request while loading must be deduplicated
        assertFalse(
            AdCenterManager.loadAvailableAds(
                context = context,
                forceManualRefresh = true,
                nowMillis = 11_000L,
                dispatchLoader = false
            )
        )

        // Simulate all 5 failing at t = 15_000L
        val failedMap = AdCenterNativeTemplate.entries.associateWith {
            NativeAdSlotState.Failed(failedAtMillis = 15_000L, errorCode = 3)
        }
        AdCenterManager.seedStateForTest(failedMap, lastBatchLoadMillis = 10_000L)
        assertEquals(0, AdCenterManager.loadedCount())

        // Manual refresh inside 60s cooldown must be blocked
        assertFalse(
            AdCenterManager.loadAvailableAds(
                context = context,
                forceManualRefresh = true,
                nowMillis = 40_000L,
                dispatchLoader = false
            )
        )
        assertTrue(AdCenterManager.remainingRefreshCooldownMillis(40_000L) > 0L)

        // Manual refresh AFTER 60s cooldown is allowed
        assertTrue(
            AdCenterManager.loadAvailableAds(
                context = context,
                forceManualRefresh = true,
                nowMillis = 75_000L,
                dispatchLoader = false
            )
        )

        // Disabling consent or AD_CENTER clears everything and blocks loads
        AdController.setConsentAllowed(false)
        assertEquals(0, AdCenterManager.slotStates.value.size)
        assertNull(AdController.resolveNativeAdUnitId(AdPlacement.AD_CENTER))
        assertFalse(
            AdCenterManager.loadAvailableAds(
                context = context,
                forceManualRefresh = true,
                nowMillis = 200_000L,
                dispatchLoader = false
            )
        )

        AdController.setConsentAllowed(true)
        AdController.setAdCenterAdsEnabled(false)
        assertFalse(AdController.isPlacementAllowed(AdPlacement.AD_CENTER))
        assertFalse(
            AdCenterManager.loadAvailableAds(
                context = context,
                forceManualRefresh = true,
                nowMillis = 300_000L,
                dispatchLoader = false
            )
        )
    }

    @Test
    fun dashboardDrawerDisplaysAdCenterMenuAndTriggersNavigation() {
        var clicked = false
        composeRule.setContent {
            ShriSanatanamTheme {
                ShriSanatanamDrawerSheet(
                    profile = DashboardProfile(naamHindi = "भक्त", username = "bhakt"),
                    onHomeClick = {},
                    onWalletClick = {},
                    onGranthalayClick = {},
                    onSangamClick = {},
                    onDrishyamClick = {},
                    onViewProfileClick = {},
                    onShareProfileClick = {},
                    onIdCardClick = {},
                    onDaanHistoryClick = {},
                    onLogoutClick = {},
                    onAdCenterClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Ad Center | विज्ञापन केंद्र").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_item_ad_center").performClick()
        assertTrue(clicked)
    }

    @Test
    fun adCenterScreenShowsHonestEmptyStateInLightAndDarkThemes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val failedMap = AdCenterNativeTemplate.entries.associateWith {
            NativeAdSlotState.Failed(failedAtMillis = 1_000L, errorCode = 2)
        }
        AdCenterManager.seedStateForTest(failedMap, lastBatchLoadMillis = 1_000L)

        var backPressed = false
        composeRule.setContent {
            ShriSanatanamTheme {
                AdCenterScreen(
                    onBackClick = { backPressed = true },
                    initialDarkTheme = false,
                    autoLoad = false
                )
            }
        }

        composeRule.onNodeWithTag("ad_center_screen_root").assertIsDisplayed()
        composeRule.onNodeWithTag("ad_center_policy_notice").assertIsDisplayed()
        composeRule.onNodeWithTag("ad_center_empty_state").assertIsDisplayed()
        composeRule.onNodeWithTag("ad_center_retry_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ad_center_empty_state").assertIsDisplayed()
        // Toggle to Dark Theme smoothly
        composeRule.onNodeWithTag("ad_center_theme_toggle").performClick()
        composeRule.onNodeWithText(context.getString(R.string.ad_center_empty_title)).assertIsDisplayed()
        // Back button invokes callback without crashing
        composeRule.onNodeWithTag("ad_center_back_button").performClick()
        assertTrue(backPressed)
    }
}
