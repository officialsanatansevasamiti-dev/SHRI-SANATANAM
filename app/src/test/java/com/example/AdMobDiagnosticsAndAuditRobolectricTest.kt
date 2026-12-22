package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConfig
import com.example.ads.AdController
import com.example.ads.AdDiagnosticEventType
import com.example.ads.AdEnvironment
import com.example.ads.AdFormat
import com.example.ads.AdMobConfiguration
import com.example.ads.AdMobDiagnostics
import com.example.ads.AdMobManager
import com.example.ads.AdPlacement
import com.example.ads.InterstitialFrequencyController
import com.example.ads.InterstitialTransitionSource
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.RequestConfiguration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdMobDiagnosticsAndAuditRobolectricTest {

    @Before
    fun setUp() {
        AdMobDiagnostics.resetForTest()
        AdMobConfiguration.setTestDeviceIds(emptyList())
        AdController.resetForTest(AdConfig(useTestMode = true))
        AdMobManager.resetForTest()
    }

    @After
    fun tearDown() {
        AdMobDiagnostics.resetForTest()
        AdMobConfiguration.setTestDeviceIds(emptyList())
        AdController.resetForTest()
        AdMobManager.resetForTest()
    }

    @Test
    fun appIdAndAllProductionAdUnitIdsAreProperlySeparatedAndValid() {
        val appId = AdMobConfiguration.ADMOB_APP_ID
        val bannerId = AdMobConfiguration.PRODUCTION_HOME_BANNER_AD_UNIT_ID
        val nativeId = AdMobConfiguration.PRODUCTION_NATIVE_AD_UNIT_ID
        val interstitialId = AdMobConfiguration.PRODUCTION_INTERSTITIAL_AD_UNIT_ID

        assertTrue("App ID must contain ~", appId.contains("~"))
        assertTrue("Banner Unit ID must contain /", bannerId.contains("/"))
        assertTrue("Native Unit ID must contain /", nativeId.contains("/"))
        assertTrue("Interstitial Unit ID must contain /", interstitialId.contains("/"))

        assertNotEquals(appId, bannerId)
        assertNotEquals(appId, nativeId)
        assertNotEquals(appId, interstitialId)
        assertEquals(4, setOf(appId, bannerId, nativeId, interstitialId).size)

        val publisherPrefix = appId.substringBefore("~")
        assertEquals(publisherPrefix, bannerId.substringBefore("/"))
        assertEquals(publisherPrefix, nativeId.substringBefore("/"))
        assertEquals(publisherPrefix, interstitialId.substringBefore("/"))

        // Debug/Test builds MUST resolve Google official sample test IDs
        assertEquals(
            AdMobConfiguration.TEST_BANNER_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.HOME_MAIN, AdFormat.BANNER, AdEnvironment.TEST)
        )
        assertEquals(
            AdMobConfiguration.TEST_NATIVE_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.SANGAM_FEED, AdFormat.NATIVE_ADVANCED, AdEnvironment.TEST)
        )
        assertEquals(
            AdMobConfiguration.TEST_INTERSTITIAL_AD_UNIT_ID,
            AdMobConfiguration.resolveAdUnitId(AdPlacement.HOME_MAIN, AdFormat.INTERSTITIAL, AdEnvironment.TEST)
        )
    }

    @Test
    fun manifestDeclaresInternetNetworkStateAndExactAppId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("Missing INTERNET permission", perms.contains(android.Manifest.permission.INTERNET))
        assertTrue("Missing ACCESS_NETWORK_STATE permission", perms.contains(android.Manifest.permission.ACCESS_NETWORK_STATE))

        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        assertEquals(
            AdMobConfiguration.ADMOB_APP_ID,
            appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")
        )
    }

    @Test
    fun testDeviceIdsAndFamilySafeRatingApplyToRequestConfiguration() {
        AdMobConfiguration.setTestDeviceIds(listOf("  ABC123TEST  ", "", "ABC123TEST", "XYZ789"))
        val reqConfig = AdMobConfiguration.buildRequestConfiguration()
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, reqConfig.maxAdContentRating)
        assertEquals(listOf("ABC123TEST", "XYZ789"), reqConfig.testDeviceIds)
    }

    @Test
    fun diagnosticsClassifyErrorCodesNoFillAndLifecycleEvents() {
        assertEquals("ERROR_CODE_NO_FILL", AdMobDiagnostics.errorCodeName(AdRequest.ERROR_CODE_NO_FILL))
        assertEquals("ERROR_CODE_NETWORK_ERROR", AdMobDiagnostics.errorCodeName(AdRequest.ERROR_CODE_NETWORK_ERROR))
        assertEquals("ERROR_CODE_INVALID_REQUEST", AdMobDiagnostics.errorCodeName(AdRequest.ERROR_CODE_INVALID_REQUEST))
        assertEquals("ERROR_CODE_APP_ID_MISSING", AdMobDiagnostics.errorCodeName(AdRequest.ERROR_CODE_APP_ID_MISSING))
        assertEquals("ERROR_CODE_INTERNAL_ERROR", AdMobDiagnostics.errorCodeName(AdRequest.ERROR_CODE_INTERNAL_ERROR))

        val noFillError = LoadAdError(
            AdRequest.ERROR_CODE_NO_FILL,
            "No ad config.",
            "com.google.android.gms.ads",
            null,
            null
        )
        AdMobDiagnostics.logAdRequestStarted("BANNER", "home_main", AdMobManager.TEST_BANNER_AD_UNIT_ID, true)
        AdMobDiagnostics.logAdLoadFailed("BANNER", "home_main", AdMobManager.TEST_BANNER_AD_UNIT_ID, noFillError)
        AdMobDiagnostics.logAdImpression("NATIVE_ADVANCED", "sangam_feed", AdMobManager.TEST_NATIVE_AD_UNIT_ID)
        AdMobDiagnostics.logAdClicked("NATIVE_ADVANCED", "sangam_feed", AdMobManager.TEST_NATIVE_AD_UNIT_ID)
        AdMobDiagnostics.logAdShowFailed(
            "INTERSTITIAL",
            "NAV_GRANTHALAY",
            AdMobManager.TEST_INTERSTITIAL_AD_UNIT_ID,
            AdError(3, "Not foreground", "com.google.android.gms.ads")
        )
        AdMobDiagnostics.logAdDismissed("INTERSTITIAL", "NAV_GRANTHALAY", AdMobManager.TEST_INTERSTITIAL_AD_UNIT_ID)

        val events = AdMobDiagnostics.events.value
        assertEquals(6, events.size)
        assertEquals(AdDiagnosticEventType.AD_REQUEST_STARTED, events[0].type)
        assertEquals(AdDiagnosticEventType.AD_LOAD_FAILED, events[1].type)
        assertTrue(events[1].isNoFill)
        assertTrue(events[1].message.contains("Google server/inventory"))
        assertEquals(AdDiagnosticEventType.AD_IMPRESSION, events[2].type)
        assertEquals(AdDiagnosticEventType.AD_CLICKED, events[3].type)
        assertEquals(AdDiagnosticEventType.AD_SHOW_FAILED, events[4].type)
        assertEquals(AdDiagnosticEventType.AD_DISMISSED, events[5].type)
    }

    @Test
    fun interstitialControllerBlocksAllProhibitedTransitions() {
        var fakeClock = 0L
        var fakeWall = 1_700_000_000_000L
        val controller = InterstitialFrequencyController(
            clockMillis = { fakeClock },
            wallClockMillis = { fakeWall }
        )
        controller.onAppForegrounded()
        fakeClock = 6L * 60_000L
        fakeWall += 6L * 60_000L

        val blockedSources = listOf(
            InterstitialTransitionSource.APP_LAUNCH,
            InterstitialTransitionSource.BACK_PRESS,
            InterstitialTransitionSource.APP_EXIT,
            InterstitialTransitionSource.READING_OR_PLAYBACK,
            InterstitialTransitionSource.LOGIN_OR_REGISTRATION,
            InterstitialTransitionSource.PAYMENT_OR_WALLET,
            InterstitialTransitionSource.FORM_SUBMISSION
        )
        blockedSources.forEach { source ->
            fakeClock += 5_000L
            assertFalse("Must block $source", controller.onEligibleTransitionAndCheckAllowed(source))
        }

        // Allowed forward navigation after cooldown & engagement succeeds
        fakeClock += 5_000L
        assertTrue(controller.onEligibleTransitionAndCheckAllowed(InterstitialTransitionSource.NAV_GRANTHALAY))
    }

    @Test
    fun initializeOnceStartsSafelyAndLogsStartEvent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdMobManager.initializeOnce(context)
        assertTrue(AdMobManager.isInitializationAttempted)
        assertTrue(AdMobDiagnostics.events.value.any { it.type == AdDiagnosticEventType.SDK_INIT_STARTED })
    }
}
