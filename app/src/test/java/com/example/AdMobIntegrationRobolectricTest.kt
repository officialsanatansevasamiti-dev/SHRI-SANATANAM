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
import com.example.ads.InterstitialTransitionSource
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
        assertEquals("ca-app-pub-5402925418465544/8331636647", AdMobManager.PRODUCTION_INTERSTITIAL_AD_UNIT_ID)

        val interstitialUnit = AdMobConfiguration.getRegisteredUnit(AdPlacement.HOME_MAIN, AdFormat.INTERSTITIAL)
        assertNotNull(interstitialUnit)
        assertEquals(
            "ca-app-pub-5402925418465544/8331636647",
            interstitialUnit?.productionAdUnitId
        )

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
    fun timeBasedInterstitialControllerEnforcesFiveMinuteEngagementCooldownAndSafeTransitions() {
        var nowMs = 1_000L
        var wallMs = 1_700_000_000_000L
        val controller = InterstitialFrequencyController(
            initialEngagementMillis = 300_000L,
            cooldownMillis = 300_000L,
            rapidTapGuardMillis = 1_500L,
            clockMillis = { nowMs },
            wallClockMillis = { wallMs }
        )

        // App enters foreground -> immediate launch transition blocked
        controller.onAppForegrounded()
        assertFalse(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_HOME))

        // 2 minutes foreground -> still blocked
        nowMs += 120_000L
        wallMs += 120_000L
        assertFalse(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_GRANTHALAY))

        // Background for 10 minutes -> MUST NOT count toward foreground engagement
        controller.onAppBackgrounded()
        nowMs += 600_000L
        wallMs += 600_000L
        controller.onAppForegrounded()
        assertEquals(120_000L, controller.getAccumulatedForegroundMillis())
        assertEquals(180_000L, controller.getRemainingInitialEngagementMillis())

        // 2m59s more foreground (total 4m59s) -> still blocked
        nowMs += 179_000L
        wallMs += 179_000L
        assertFalse(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_SANGAM))

        // Wait 2s past rapid-tap guard (total 5m01s) -> blocked sources STILL NEVER allowed
        nowMs += 2_000L
        wallMs += 2_000L
        listOf(
            InterstitialTransitionSource.BACK_PRESS,
            InterstitialTransitionSource.APP_EXIT,
            InterstitialTransitionSource.APP_LAUNCH,
            InterstitialTransitionSource.READING_OR_PLAYBACK,
            InterstitialTransitionSource.LOGIN_OR_REGISTRATION,
            InterstitialTransitionSource.PAYMENT_OR_WALLET,
            InterstitialTransitionSource.FORM_SUBMISSION
        ).forEach { blockedSource ->
            assertFalse(
                "Blocked source $blockedSource must never show interstitial",
                controller.onEligibleTransitionAndCheckAllowed(blockedSource)
            )
            nowMs += 2_000L
            wallMs += 2_000L
        }

        // Rapid repeated tap within 1.5s -> blocked
        assertTrue(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_DASHBOARD))
        nowMs += 500L
        wallMs += 500L
        assertFalse(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_HOME))

        // Natural forward transition after rapid-tap guard -> allowed & slot acquired
        nowMs += 2_000L
        wallMs += 2_000L
        assertTrue(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_ASTROLOGY))
        assertTrue(controller.tryAcquireShowSlot())
        // Concurrent overlap blocked
        assertFalse(controller.tryAcquireShowSlot())

        // Dismiss -> starts strict 5-minute cooldown
        controller.recordDismissed()
        assertEquals(300_000L, controller.getRemainingCooldownMillis())

        // 4m59s after dismissal -> blocked
        nowMs += 299_000L
        wallMs += 299_000L
        assertFalse(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_HOME))
        assertFalse(controller.tryAcquireShowSlot())

        // After 5m02s cooldown -> eligible again on natural forward transition
        nowMs += 3_000L
        wallMs += 3_000L
        assertTrue(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_GRANTHALAY))
        assertTrue(controller.tryAcquireShowSlot())
        controller.recordDismissed()

        // Persisted wall-clock cooldown survives simulated process restart
        val restartedController = InterstitialFrequencyController(
            initialEngagementMillis = 0L,
            cooldownMillis = 300_000L,
            clockMillis = { nowMs + 10_000L },
            wallClockMillis = { wallMs + 60_000L }
        )
        restartedController.seedLastDismissedWallClock(wallMs)
        restartedController.onAppForegrounded()
        assertFalse(restartedController.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_HOME))
        assertTrue(restartedController.getRemainingCooldownMillis() >= 240_000L)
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
