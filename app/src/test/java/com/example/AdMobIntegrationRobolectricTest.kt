package com.example

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdEnvironment
import com.example.ads.AdFormat
import com.example.ads.AdMobBanner
import com.example.ads.AdMobConfiguration
import com.example.ads.AdMobInterstitialManager
import com.example.ads.AdMobManager
import com.example.ads.AdPlacement
import com.example.ads.BannerAdState
import com.example.ads.BannerContainerStyle
import com.example.ads.InterstitialFrequencyController
import com.example.ui.theme.ShriSanatanamTheme
import com.google.android.gms.ads.RequestConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdMobIntegrationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetAdsState() {
        AdMobInterstitialManager.resetStateForTest()
    }

    @Test
    fun admobConstantsMatchProvidedIdsExactly() {
        assertEquals("ca-app-pub-5402925418465544~9818309832", AdMobManager.ADMOB_APP_ID)
        assertEquals("ca-app-pub-5402925418465544~9818309832", AdMobConfiguration.ADMOB_APP_ID)
        assertEquals("ca-app-pub-3940256099942544/9214589741", AdMobManager.TEST_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/3869501660", AdMobManager.PRODUCTION_HOME_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/3869501660", AdMobManager.PRODUCTION_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/1033173712", AdMobManager.TEST_INTERSTITIAL_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/4895938021", AdMobManager.PRODUCTION_INTERSTITIAL_AD_UNIT_ID)

        val homeUnit = AdMobConfiguration.getRegisteredUnit(AdPlacement.HOME_MAIN, AdFormat.BANNER)
        assertNotNull(homeUnit)
        assertEquals("Shri Sanatanam - Home Banner", homeUnit?.unitName)
        assertEquals(
            AdMobConfiguration.TEST_BANNER_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.HOME_MAIN, AdFormat.BANNER, AdEnvironment.TEST)
        )
        assertEquals(
            AdMobConfiguration.PRODUCTION_HOME_BANNER_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.HOME_MAIN, AdFormat.BANNER, AdEnvironment.PRODUCTION)
        )

        assertEquals(AdMobManager.TEST_BANNER_AD_UNIT_ID, AdMobManager.resolveHomeBannerAdUnitId(useTestAds = true))
        assertEquals(
            AdMobManager.PRODUCTION_HOME_BANNER_AD_UNIT_ID,
            AdMobManager.resolveHomeBannerAdUnitId(useTestAds = false)
        )
        assertEquals(AdMobManager.TEST_BANNER_AD_UNIT_ID, AdMobManager.resolveBannerAdUnitId(useTestAds = true))
        assertEquals(
            AdMobManager.PRODUCTION_BANNER_AD_UNIT_ID,
            AdMobManager.resolveBannerAdUnitId(useTestAds = false)
        )
        assertEquals(
            AdMobManager.TEST_INTERSTITIAL_AD_UNIT_ID,
            AdMobManager.resolveInterstitialAdUnitId(useTestAds = true)
        )
        assertEquals(
            AdMobManager.PRODUCTION_INTERSTITIAL_AD_UNIT_ID,
            AdMobManager.resolveInterstitialAdUnitId(useTestAds = false)
        )

        assertEquals(
            RequestConfiguration.MAX_AD_CONTENT_RATING_G,
            AdMobConfiguration.buildRequestConfiguration().maxAdContentRating
        )
    }

    @Test
    fun androidManifestContainsExactAdMobApplicationId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        val appId = appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")
        assertEquals("ca-app-pub-5402925418465544~9818309832", appId)
    }

    @Test
    fun initializeOnceAndAdMobBannerComposeSafelyWithoutCrashing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdMobManager.initializeOnce(context)
        AdMobManager.initializeOnce(context)
        assertTrue(AdMobManager.isInitializationAttempted)

        val states = mutableListOf<BannerAdState>()
        composeRule.setContent {
            ShriSanatanamTheme {
                AdMobBanner(
                    placement = AdPlacement.HOME_MAIN,
                    style = BannerContainerStyle.PREMIUM_FRAME,
                    onStateChanged = { states += it },
                    testTag = "test_banner_node"
                )
                // Strictly excluded reading placement must not compose a banner
                AdMobBanner(
                    placement = AdPlacement.GRANTHALAY_READER,
                    style = BannerContainerStyle.PREMIUM_FRAME,
                    testTag = "excluded_reader_banner_node"
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_banner_node").assertExists()
        composeRule.onNodeWithTag("excluded_reader_banner_node").assertDoesNotExist()
        assertTrue(states.isNotEmpty())
    }

    @Test
    fun frequencyControllerEnforcesWarmupCooldownAndSessionCap() {
        var nowMs = 1_000L
        val controller = InterstitialFrequencyController(
            minWarmupTransitions = 2,
            cooldownMillis = 120_000L,
            maxAdsPerSession = 2,
            clockMillis = { nowMs }
        )

        // First 2 transitions skipped during warmup
        assertFalse(controller.onEligibleTransitionAndCheckAllowed())
        assertFalse(controller.onEligibleTransitionAndCheckAllowed())

        // 3rd transition allowed -> show #1
        assertTrue(controller.onEligibleTransitionAndCheckAllowed())
        assertTrue(controller.tryAcquireShowSlot())
        // Overlapping show blocked
        assertFalse(controller.tryAcquireShowSlot())

        controller.recordDismissed()

        // Immediately after dismissal -> cooldown blocks show
        nowMs += 30_000L
        assertFalse(controller.onEligibleTransitionAndCheckAllowed())
        assertFalse(controller.tryAcquireShowSlot())

        // After 120s cooldown -> allowed again -> show #2
        nowMs += 95_000L
        assertTrue(controller.onEligibleTransitionAndCheckAllowed())
        assertTrue(controller.tryAcquireShowSlot())
        controller.recordDismissed()

        // Even after cooldown elapses, session cap (2) blocks #3
        nowMs += 300_000L
        assertFalse(controller.onEligibleTransitionAndCheckAllowed())
        assertFalse(controller.tryAcquireShowSlot())
    }

    @Test
    fun interstitialManagerContinuesNavigationImmediatelyWhenAdUnavailableOrActivityInvalid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdMobInterstitialManager.preload(context)

        var nullActivityCalls = 0
        AdMobInterstitialManager.showIfEligible(null) {
            nullActivityCalls++
        }
        assertEquals(1, nullActivityCalls)

        val controller = Robolectric.buildActivity(Activity::class.java).create().start().resume()
        val activity = controller.get()

        var liveActivityUnloadedCalls = 0
        AdMobInterstitialManager.showIfEligible(activity) {
            liveActivityUnloadedCalls++
        }
        assertEquals(1, liveActivityUnloadedCalls)

        activity.finish()
        var finishingActivityCalls = 0
        AdMobInterstitialManager.showIfEligible(activity) {
            finishingActivityCalls++
        }
        assertEquals(1, finishingActivityCalls)

        AdMobInterstitialManager.onActivityDestroyed(activity)
    }
}
